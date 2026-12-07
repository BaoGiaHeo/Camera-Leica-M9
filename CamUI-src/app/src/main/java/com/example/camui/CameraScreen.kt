package com.example.camui

import android.Manifest
import android.content.ContentValues
import android.content.BroadcastReceiver
import android.content.Intent
import android.content.IntentFilter
import android.content.ContentUris
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.graphics.Point
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.MediaDataSource
import android.media.MediaActionSound
import android.os.Build
import android.os.BatteryManager
import android.os.PowerManager
import android.os.SystemClock
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.CaptureResult
import android.hardware.camera2.TotalCaptureResult
import android.hardware.camera2.params.RggbChannelVector
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Rational
import android.util.Log
import android.util.Size
import android.util.Range
import android.view.Surface
import android.view.HapticFeedbackConstants
import android.view.OrientationEventListener
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.core.UseCaseGroup
import androidx.camera.core.ViewPort
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.extensions.ExtensionMode
import androidx.camera.extensions.ExtensionsManager
import androidx.camera.view.PreviewView
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceContour
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.face.FaceLandmark
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.mandatorySystemGestures
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.produceState
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.geometry.Size as DrawSize
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Observer
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume


private tailrec fun Context.findHostActivity(): android.app.Activity? = when (this) {
    is android.app.Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

private fun currentDisplayIsLandscape(context: Context): Boolean {
    val display = context.display
    if (display != null) {
        val size = Point()
        val hasDisplayBounds = runCatching {
            display.getRealSize(size)
            size.x > 0 && size.y > 0
        }.getOrDefault(false)
        if (hasDisplayBounds) return size.x > size.y
    }
    return context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
}

/**
 * Tracks only the two physical landscape quadrants while the app remains landscape-only.
 * The circular low-pass filter and hysteresis prevent rotation oscillation near boundaries.
 */
private class SensorOrientationManager {
    private var smoothedDegrees: Float? = null
    private var lastValidRotation: Int? = null

    fun update(rawDegrees: Int): Int? {
        if (rawDegrees == OrientationEventListener.ORIENTATION_UNKNOWN) return null
        val raw = ((rawDegrees % 360) + 360) % 360
        val previous = smoothedDegrees
        val filtered = if (previous == null) {
            raw.toFloat()
        } else {
            val delta = ((raw - previous + 540f) % 360f) - 180f
            (previous + delta * 0.28f + 360f) % 360f
        }
        smoothedDegrees = filtered

        // Accept all four quadrants; hysteresis below rejects borderline hand movement.
        val candidate = DeviceRotationPolicy.rotationCandidate(filtered)
        val current = lastValidRotation
        if (current == null) {
            lastValidRotation = candidate
            return candidate
        }
        if (candidate != current) {
            val center = when (candidate) {
                Surface.ROTATION_0 -> 0f
                Surface.ROTATION_90 -> 270f
                Surface.ROTATION_180 -> 180f
                else -> 90f
            }
            val difference = kotlin.math.abs(((filtered - center + 540f) % 360f) - 180f)
            if (difference <= 33f) lastValidRotation = candidate
        }
        return lastValidRotation
    }
}

private const val DEBUG_FUJI_LAYOUT = false

private enum class RatioUiTransitionState { Idle, FadingOut, Swapping, FadingIn }

private val meteringModes = listOf("Center", "Matrix", "Spot")
private val wbModes = listOf(
    "Auto" to CaptureRequest.CONTROL_AWB_MODE_AUTO,
    "Daylight" to CaptureRequest.CONTROL_AWB_MODE_DAYLIGHT,
    "Cloudy" to CaptureRequest.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT,
    "Tungsten" to CaptureRequest.CONTROL_AWB_MODE_INCANDESCENT,
    "Fluorescent" to CaptureRequest.CONTROL_AWB_MODE_FLUORESCENT
)

/**
 * Loads the platform shutter fallback away from the camera/UI thread.
 * MediaActionSound.load() can block on cold storage; initializing it at file
 * scope delayed the first Compose frame by more than a second on the CI device.
 */
private object SystemShutterSoundFallback {
    private val executor = java.util.concurrent.Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "FujiSystemShutterSound").apply { isDaemon = true }
    }

    @Volatile private var sound: MediaActionSound? = null
    @Volatile private var loadQueued = false

    fun preload() {
        if (sound != null || loadQueued) return
        synchronized(this) {
            if (sound != null || loadQueued) return
            loadQueued = true
            executor.execute {
                val prepared = runCatching {
                    MediaActionSound().apply { load(MediaActionSound.SHUTTER_CLICK) }
                }.onFailure {
                    android.util.Log.w("FUJI_SHUTTER", "System shutter fallback preload failed", it)
                }.getOrNull()
                sound = prepared
                if (prepared == null) {
                    synchronized(this) { loadQueued = false }
                }
            }
        }
    }

    fun play() {
        preload()
        executor.execute {
            val current = sound ?: return@execute
            runCatching { current.play(MediaActionSound.SHUTTER_CLICK) }
                .onFailure { android.util.Log.w("FUJI_SHUTTER", "System shutter fallback failed", it) }
        }
    }
}

private fun playSystemShutterFallback() {
    SystemShutterSoundFallback.play()
}

private fun playConfiguredShutterSound(context: Context) {
    val preferences = (context.findHostActivity() ?: context).getSharedPreferences("fujifilm_settings", Context.MODE_PRIVATE)
    if (!preferences.getBoolean("shutter_sound_enabled", true)) {
        android.util.Log.d("LUNANOVA_SHUTTER", "SKIP shutter sound disabled by user")
        return
    }
    val master = preferences.getInt("sound_master_volume", 85).coerceIn(0, 100) / 100f
    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
    if (master <= 0f || audioManager?.ringerMode == android.media.AudioManager.RINGER_MODE_SILENT) {
        android.util.Log.d("LUNANOVA_SHUTTER", "SKIP master volume is zero or device is silent")
        return
    }
    val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    val player = runCatching {
        MediaPlayer.create(
            context,
            R.raw.fuji_mechanical_shutter_31,
            attributes,
            android.media.AudioManager.AUDIO_SESSION_ID_GENERATE
        )
    }.getOrNull()
    if (player == null) {
        android.util.Log.w("LUNANOVA_SHUTTER", "Bundled mechanical shutter MP3 could not be opened; using system fallback")
        playSystemShutterFallback()
        return
    }
    player.setVolume(master, master)
    player.setOnCompletionListener { it.release() }
    player.setOnErrorListener { mediaPlayer, what, extra ->
        android.util.Log.w("LUNANOVA_SHUTTER", "Mechanical shutter MP3 playback failed: $what/$extra")
        mediaPlayer.release()
        playSystemShutterFallback()
        true
    }
    runCatching { player.start() }.onFailure {
        android.util.Log.w("LUNANOVA_SHUTTER", "Could not start bundled mechanical shutter MP3", it)
        runCatching { player.release() }
        playSystemShutterFallback()
    }
}

/**
 * Saves one native JPEG burst frame. A failed frame only returns null; it does not
 * cancel the remaining burst. The caller spaces requests by a best-effort 200 ms.
 */
private suspend fun saveBurstFrame(
    context: Context,
    capture: ImageCapture,
    executor: java.util.concurrent.Executor,
    sessionId: String,
    frameIndex: Int,
    folder: String = "Burst",
    filePrefix: String = "FUJI_BURST",
    publishOnSave: Boolean = true
): Uri? = suspendCancellableCoroutine { continuation ->
    val name = "${filePrefix}_${sessionId}_${(frameIndex + 1).toString().padStart(2, '0')}.jpg"
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, name)
        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
        put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/FujifilmMode/$folder")
        put(MediaStore.Images.Media.IS_PENDING, 1)
    }
    val output = runCatching {
// JPEG_INTERMEDIATE_ALLOWLIST: CameraX capture JPEG is an IS_PENDING source frame; final photo is rewritten through WatermarkFinalizer/ImageSink.
        ImageCapture.OutputFileOptions.Builder(
            context.contentResolver,
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            values
        ).build()
    }.getOrElse {
        android.util.Log.w("FUJI_BURST", "Could not prepare frame ${frameIndex + 1}", it)
        if (continuation.isActive) continuation.resume(null)
        return@suspendCancellableCoroutine
    }
    capture.takePicture(output, executor, object : ImageCapture.OnImageSavedCallback {
        override fun onImageSaved(results: ImageCapture.OutputFileResults) {
            val savedUri = results.savedUri
            if (savedUri != null && publishOnSave) {
                runCatching {
                    context.contentResolver.update(
                        savedUri,
                        ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) },
                        null,
                        null
                    )
                }.onFailure {
                    android.util.Log.w("FUJI_BURST", "Could not publish frame " + (frameIndex + 1), it)
                }
            }
            if (continuation.isActive) continuation.resume(savedUri)
        }

        override fun onError(exception: androidx.camera.core.ImageCaptureException) {
            android.util.Log.w("FUJI_BURST", "Frame ${frameIndex + 1} failed; continuing burst", exception)
            if (continuation.isActive) continuation.resume(null)
        }
    })
}

private data class FujifilmBurstFrameRequest(
    val frameIndex: Int,
    val uri: Uri?,
    val captureTimestampMillis: Long,
    val requestElapsedRealtimeMs: Long,
    val frameSavedElapsedRealtimeMs: Long
)

private data class FujifilmBurstFrameFinalization(
    val published: Boolean,
    val watermarkEnabled: Boolean,
    val watermarkPrinted: Boolean,
    val width: Int,
    val height: Int,
    val stageTimesMs: Map<String, Long>,
    val errorMessage: String?
)

private suspend fun finalizeFujifilmBurstFrame(
    context: Context,
    uri: Uri,
    focal: String,
    aperture: String,
    shutter: String,
    iso: String,
    captureTimestampMillis: Long,
    captureLatencyMs: Long
): FujifilmBurstFrameFinalization = withContext(Dispatchers.IO) {
    val stageTimes = linkedMapOf<String, Long>()
    stageTimes["Chụp"] = captureLatencyMs.coerceAtLeast(0L)
    val watermarkEnabled = WatermarkPreferences.isEnabled(context)
    val watermarkStartedAt = SystemClock.elapsedRealtime()
    runCatching {
        WatermarkFinalizer.ensure(
            context = context,
            uri = uri,
            focal = focal,
            aperture = aperture,
            shutter = shutter,
            iso = iso,
            captureTimestampMillis = captureTimestampMillis,
            onStageDuration = { stage, duration -> stageTimes[stage] = duration }
        )
    }.onFailure {
        android.util.Log.e("FUJI_BURST", "Watermark/filter finalization failed for frame $uri", it)
    }
    if (stageTimes["Watermark"] == null) {
        stageTimes["Watermark"] = SystemClock.elapsedRealtime() - watermarkStartedAt
    }

    val marker = runCatching { ImageSink.readWatermarkMarker(context, uri) }.getOrNull()
    val watermarkPrinted = watermarkEnabled && marker == "FM-WM=1" &&
        runCatching { ImageSink.verifyStoredWatermark(context, uri) }.getOrDefault(false)
    val watermarkDecisionVerified = if (watermarkEnabled) watermarkPrinted else marker == "FM-WM=0"
    val errors = ArrayList<String>()
    if (!watermarkDecisionVerified) {
        errors += "watermark/LUT chưa xác minh"
        CaptureDiagnostics.recordWarning(
            context,
            "Khung Burst chưa xác minh được watermark/LUT: frame=$uri enabled=$watermarkEnabled marker=$marker."
        )
    }

    val metadataStartedAt = SystemClock.elapsedRealtime()
    val metadataPublished = runCatching { finalizeCapturedImageMetadata(context, uri) }.getOrDefault(false)
    stageTimes["Metadata"] = SystemClock.elapsedRealtime() - metadataStartedAt
    if (!metadataPublished) {
        errors += "metadata chưa xác minh"
        CaptureDiagnostics.recordWarning(context, "Không xác minh được metadata cho khung Burst $uri.")
    }

    val publishStartedAt = SystemClock.elapsedRealtime()
    val published = runCatching {
        context.contentResolver.update(
            uri,
            ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) },
            null,
            null
        ) > 0
    }.onFailure {
        android.util.Log.e("FUJI_BURST", "Could not publish finalized burst frame $uri", it)
    }.getOrDefault(false)
    stageTimes["Ghi file"] = SystemClock.elapsedRealtime() - publishStartedAt
    if (!published) errors += "MediaStore không công bố được ảnh"

    val dimensions = runCatching { CaptureDiagnostics.readImageDimensions(context, uri) }
        .getOrDefault(0 to 0)
    FujifilmBurstFrameFinalization(
        published = published,
        watermarkEnabled = watermarkEnabled,
        watermarkPrinted = watermarkPrinted,
        width = dimensions.first,
        height = dimensions.second,
        stageTimesMs = stageTimes,
        errorMessage = errors.takeIf { it.isNotEmpty() }?.joinToString("; ")
    )
}

/** Select the nearest supported native JPEG size around the 12.5MP Photo target. */
private fun preferredPhotoJpegSize(
    context: Context,
    cameraId: String?,
    targetAspectRatio: Float,
    targetPixels: Long = 12_500_000L
): Size? {
    if (cameraId.isNullOrBlank()) return null
    val sizes = runCatching {
        CameraEnumerator.requireCharacteristics(context, cameraId)
            .get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
            ?.getOutputSizes(ImageFormat.JPEG)
            ?.toList()
    }.getOrNull().orEmpty().filter { it.width > 0 && it.height > 0 }
    if (sizes.isEmpty()) return null
    val lowerOrEqual = sizes.filter { it.width.toLong() * it.height.toLong() <= targetPixels }
    val candidates = if (lowerOrEqual.isNotEmpty()) lowerOrEqual else sizes
    return candidates.minWithOrNull(
        compareBy<Size> {
            kotlin.math.abs(it.width.toLong() * it.height.toLong() - targetPixels)
        }.thenBy {
            kotlin.math.abs(it.width.toFloat() / it.height.toFloat() - targetAspectRatio)
        }
    )
}

/** Chooses a real RAW_SENSOR output size near 50MP; never interpolates a DNG. */
private fun preferredPhotoRawSize(
    context: Context,
    cameraId: String?,
    targetAspectRatio: Float,
    targetPixels: Long = 50_000_000L
): Size? {
    if (cameraId.isNullOrBlank()) return null
    val sizes = runCatching {
        CameraEnumerator.requireCharacteristics(context, cameraId)
            .get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
            ?.getOutputSizes(ImageFormat.RAW_SENSOR)
            ?.toList()
    }.getOrNull().orEmpty().filter { it.width > 0 && it.height > 0 }
    if (sizes.isEmpty()) return null
    val atOrBelowTarget = sizes.filter { it.width.toLong() * it.height.toLong() <= targetPixels }
    val candidates = if (atOrBelowTarget.isNotEmpty()) atOrBelowTarget else sizes
    return candidates.minWithOrNull(
        compareBy<Size> {
            kotlin.math.abs(it.width.toLong() * it.height.toLong() - targetPixels)
        }.thenBy {
            kotlin.math.abs(it.width.toFloat() / it.height.toFloat() - targetAspectRatio)
        }
    )
}

private class MlKitFaceDetectorHolder {
    private var detector: FaceDetector? = null
    private var disposed = false

    @Synchronized
    fun install(candidate: FaceDetector) {
        if (disposed) runCatching { candidate.close() } else detector = candidate
    }

    @Synchronized
    fun current(): FaceDetector? = if (disposed) null else detector

    @Synchronized
    fun close() {
        disposed = true
        detector?.let { current -> runCatching { current.close() } }
        detector = null
    }
}

@Composable
private fun rememberFujiLeatherPainter(): Painter {
    val context = LocalContext.current
    return remember(context) {
        val bitmap = runCatching {
            context.resources.openRawResource(R.drawable.fuji_leather_texture).use { stream ->
                requireNotNull(BitmapFactory.decodeStream(stream)) { "fuji_leather_texture.webp returned no bitmap" }
            }
        }.onFailure {
            Log.w("FujiLeather", "Leather texture could not be decoded; using safe fallback.", it)
        }.getOrNull()
        bitmap?.asImageBitmap()?.let { BitmapPainter(it) }
            ?: ColorPainter(Color(0xFF25211D))
    }
}

@OptIn(androidx.camera.core.ExperimentalZeroShutterLag::class)
@Composable
fun CameraScreen(
    onOpenSettings: () -> Unit,
    onOpenToolbox: () -> Unit,
    onOpenContentManagement: () -> Unit,
    onOpenAlbum: (Uri?) -> Unit,
    showGrid: Boolean,
    onShowGrid: (Boolean) -> Unit,
    showHist: Boolean,
    onShowHist: (Boolean) -> Unit,
    focusPeaking: Boolean,
    onFocusPeaking: (Boolean) -> Unit,
    ratioIdx: Int,
    onRatio: (Int) -> Unit,
    performanceMode: Boolean = false,
    thermalStatus: Int = PowerManager.THERMAL_STATUS_NONE,
    onOpenWatermarkPanel: () -> Unit = {},
    cameraScreenVisible: Boolean = true
) {
    val context = LocalContext.current
    // Reuse the Activity context whose preferences MainActivity opened before Compose starts.
    // The localized LocalContext wrapper has a separate SharedPreferences cache; its first
    // getSharedPreferences() call caused a multi-second stall during initial camera composition.
    val preferencesContext = remember(context) { context.findHostActivity() ?: context }
    LaunchedEffect(Unit) {
        SystemShutterSoundFallback.preload()
    }
    val deepBurstEngine = remember(context) { UltraFastBurstEngine(context.applicationContext) }
    val deepBurstIso = remember { java.util.concurrent.atomic.AtomicInteger(200) }
    val deepBurstExposureNs = remember { java.util.concurrent.atomic.AtomicLong(10_000_000L) }
    val cameraScreenVisibleState = rememberUpdatedState(cameraScreenVisible)
    val performanceModeState = rememberUpdatedState(performanceMode)
    // The exclusive Deep Camera2 path is disabled while CameraX must remain bound.
    // Avoid scanning all physical sensors during normal camera startup.
    DisposableEffect(deepBurstEngine) {
        onDispose { runCatching { deepBurstEngine.shutdown() } }
    }
    val configuration = LocalConfiguration.current
    val localView = LocalView.current
    val screenProfile = rememberScreenProfile()
    val designScale = remember(screenProfile.widthDp, screenProfile.heightDp) { FujiCameraDesign.scale(screenProfile.widthDp, screenProfile.heightDp) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val mainExecutor = remember { ContextCompat.getMainExecutor(context) }
    val analysisExecutor = remember {
        Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "FujiCameraAnalysis").apply { isDaemon = true }
        }
    }
    // Cold ML Kit initialization can scan model metadata; keep that disk work off the UI thread.
    val faceDetector = remember { MlKitFaceDetectorHolder() }
    val faceDetectorInitializer = remember {
        Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "FujiFaceDetectorInit").apply { isDaemon = true }
        }
    }
    val faceDetectionBusy = remember { java.util.concurrent.atomic.AtomicBoolean(false) }
    DisposableEffect(faceDetector, faceDetectorInitializer, analysisExecutor) {
        faceDetectorInitializer.execute {
            val created = runCatching {
                FaceDetection.getClient(
                    FaceDetectorOptions.Builder()
                        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                        .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
                        .setContourMode(FaceDetectorOptions.CONTOUR_MODE_ALL)
                        // Face classification probabilities are not consumed by AF/eye selection.
                        .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_NONE)
                        .setMinFaceSize(0.08f)
                        .enableTracking()
                        .build()
                )
            }.onFailure {
                android.util.Log.e("FUJI_FACE_TRACK", "ML Kit face detector initialization failed.", it)
            }.getOrNull()
            if (created != null) faceDetector.install(created)
        }
        onDispose {
            faceDetector.close()
            faceDetectorInitializer.shutdownNow()
            analysisExecutor.shutdownNow()
        }
    }
    val initialDeviceRotation = remember(localView) {
        localView.display?.rotation ?: Surface.ROTATION_0
    }
    var targetRotation by remember { mutableIntStateOf(initialDeviceRotation) }
    val latestTargetRotation = rememberUpdatedState(targetRotation)
    val physicalOrientationTracker = remember(localView) { SensorOrientationManager() }
    DisposableEffect(localView, physicalOrientationTracker) {
        val orientationListener = object : OrientationEventListener(context) {
            override fun onOrientationChanged(orientation: Int) {
                val physicalRotation = physicalOrientationTracker.update(orientation) ?: return
                if (latestTargetRotation.value != physicalRotation) {
                    targetRotation = physicalRotation
                    android.util.Log.i(
                        "FUJI_ORIENTATION",
                        "PHYSICAL_ROTATION rotation=$physicalRotation captureLandscape=" +
                            DeviceRotationPolicy.isLandscapeCaptureRotation(physicalRotation)
                    )
                }
            }
        }
        if (orientationListener.canDetectOrientation()) orientationListener.enable()
        else android.util.Log.w("FUJI_ORIENTATION", "Orientation sensor unavailable; keeping display rotation")
        onDispose { orientationListener.disable() }
    }
    var cameraBindGeneration by remember { mutableIntStateOf(0) }
    // 3.1.0 is a landscape-only camera surface. Keep UI and preview geometry fixed.
    val isLandscape = true
    val uiIsLandscape = true
    // Fade only the live viewfinder while its geometry changes; the hardware UI stays landscape.
    val previewOrientationAlpha = remember { Animatable(1f) }
    val ratioUiAlpha = remember { Animatable(1f) }
    var ratioTransitionState by remember { mutableStateOf(RatioUiTransitionState.Idle) }
    val ratioTransitionInProgress = ratioTransitionState != RatioUiTransitionState.Idle

    fun changeAspectRatio(nextIndex: Int) {
        val selectedIndex = nextIndex.coerceIn(0, aspectRatios.lastIndex)
        if (selectedIndex == ratioIdx || ratioTransitionState != RatioUiTransitionState.Idle) return
        scope.launch {
            try {
                ratioTransitionState = RatioUiTransitionState.FadingOut
                ratioUiAlpha.animateTo(0f, animationSpec = tween(100, easing = FastOutSlowInEasing))
                ratioTransitionState = RatioUiTransitionState.Swapping
                onRatio(selectedIndex)
                // The selected ratio is part of the CameraX ViewPort. Give Compose one frame
                // to publish the new state before the preview/session rebind starts.
                delay(24L)
                ratioTransitionState = RatioUiTransitionState.FadingIn
                ratioUiAlpha.animateTo(1f, animationSpec = tween(120, easing = FastOutSlowInEasing))
            } finally {
                withContext(NonCancellable) {
                    ratioUiAlpha.snapTo(1f)
                    ratioTransitionState = RatioUiTransitionState.Idle
                }
            }
        }
    }

    // The ratio transition fades the viewfinder chrome while CameraX rebinds the ViewPort.
    // Track camera use-case geometry so the shutter waits until the landscape binding is current.
    var boundCameraRotation by remember { mutableIntStateOf(targetRotation) }
    var boundCameraLandscape by remember { mutableStateOf(DeviceRotationPolicy.isLandscapeCaptureRotation(targetRotation)) }
    val focusPeakingEnabled = rememberUpdatedState(focusPeaking)
    val facePreferences = remember(preferencesContext) { preferencesContext.getSharedPreferences("fujifilm_settings", Context.MODE_PRIVATE) }
    var faceTrackingMode by remember {
        mutableStateOf(
            facePreferences.getString(
                "face_tracking_mode",
                if (facePreferences.contains("face_tracking_enabled") &&
                    !facePreferences.getBoolean("face_tracking_enabled", true)
                ) "off" else "face_eye"
            )?.takeIf { it in setOf("off", "face", "face_eye") } ?: "face_eye"
        )
    }
    val faceTrackingEnabled = faceTrackingMode != "off"
    val faceTrackingEnabledState = rememberUpdatedState(faceTrackingEnabled)
    val faceTrackingModeState = rememberUpdatedState(faceTrackingMode)
    var hardwareFaceDetectionAvailable by remember { mutableStateOf(false) }
    val hardwareFaceDetectionAvailableState = rememberUpdatedState(hardwareFaceDetectionAvailable)
    val useMlFaceDetectionState = rememberUpdatedState(
        faceTrackingEnabled && shouldUseMlKitFaceDetection(
            faceTrackingMode,
            hardwareFaceDetectionAvailable
        )
    )
    val faceTrackSmoother = remember { FaceTrackSmoother() }
    val primaryEyeSelector = remember { PrimaryEyeSelector() }
    val eyeSwitchRateTracker = remember { EyeSwitchRateTracker() }
    // Face landmarks are AF input, not part of the active HUD. Keep stable holders so
    // ML Kit updates do not recompose the entire camera screen up to 15 times per second.
    val faceTrackCenterState = remember { mutableStateOf<Offset?>(null) }
    val faceTrackSizeState = remember { mutableStateOf<Offset?>(null) }
    val faceEyeCenterState = remember { mutableStateOf<Offset?>(null) }
    val faceLeftEyeCenterState = remember { mutableStateOf<Offset?>(null) }
    val faceRightEyeCenterState = remember { mutableStateOf<Offset?>(null) }
    var preferredFaceCenter by remember { mutableStateOf<Offset?>(null) }
    val preferredFaceCenterState = rememberUpdatedState(preferredFaceCenter)
    var manualAfOverrideUntilMs by remember { mutableLongStateOf(0L) }
    val manualAfOverrideUntilMsState = rememberUpdatedState(manualAfOverrideUntilMs)
    var centerAfPoint by remember { mutableStateOf(Offset(0.5f, 0.5f)) }
    var centerAfStatus by remember { mutableIntStateOf(0) }
    LaunchedEffect(faceTrackingMode) {
        facePreferences.edit()
            .putString("face_tracking_mode", faceTrackingMode)
            .putBoolean("face_tracking_enabled", faceTrackingMode != "off")
            .apply()
        faceTrackSmoother.reset()
        primaryEyeSelector.reset()
        if (faceTrackingMode == "off") {
            faceTrackCenterState.value = null
            faceTrackSizeState.value = null
            faceEyeCenterState.value = null
            faceLeftEyeCenterState.value = null
            faceRightEyeCenterState.value = null
            preferredFaceCenter = null
            centerAfStatus = 0
        }
    }
    val sensorManager = remember(context) {
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    }
    val levelSensor = remember(sensorManager) {
        sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    }
    var levelEnabled by remember {
        mutableStateOf(preferencesContext.getSharedPreferences("fujifilm_settings", 0)
            .getBoolean("viewfinder_level_enabled", true))
    }
    val horizonRollDegreesState = remember { mutableFloatStateOf(0f) }
    val levelFilter = remember(levelSensor) { OneEuroFilter() }
    DisposableEffect(sensorManager, levelSensor, levelEnabled, cameraScreenVisible, performanceModeState.value) {
        if (sensorManager == null || levelSensor == null || !levelEnabled || !cameraScreenVisible) {
            if (kotlin.math.abs(horizonRollDegreesState.floatValue) >= 0.02f) horizonRollDegreesState.floatValue = 0f
            onDispose { }
        } else {
            val rotationMatrix = FloatArray(9)
            var lastPublishedLevelSampleNs = 0L
            val listener = object : SensorEventListener {
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

                override fun onSensorChanged(event: SensorEvent?) {
                    val sample = event ?: return
                    if (!CameraAnalysisPolicy.shouldPublishLevelSample(
                            lastPublishedLevelSampleNs,
                            sample.timestamp
                        )
                    ) return
                    lastPublishedLevelSampleNs = sample.timestamp

                    val gravityX: Float
                    val gravityY: Float
                    val gravityZ: Float
                    when (sample.sensor.type) {
                        Sensor.TYPE_ROTATION_VECTOR -> {
                            SensorManager.getRotationMatrixFromVector(rotationMatrix, sample.values)
                            // R maps device axes to world axes. R^T * (0, 0, g)
                            // reconstructs gravity in the device coordinate system.
                            val g = SensorManager.GRAVITY_EARTH
                            gravityX = rotationMatrix[6] * g
                            gravityY = rotationMatrix[7] * g
                            gravityZ = rotationMatrix[8] * g
                        }
                        else -> {
                            gravityX = sample.values.getOrElse(0) { 0f }
                            gravityY = sample.values.getOrElse(1) { 0f }
                            gravityZ = sample.values.getOrElse(2) { 0f }
                        }
                    }
                    val magnitude = kotlin.math.sqrt(
                        gravityX * gravityX + gravityY * gravityY + gravityZ * gravityZ
                    )
                    if (HorizonLevelPolicy.isNearFlat(gravityZ, magnitude)) {
                        levelFilter.reset()
                        if (kotlin.math.abs(horizonRollDegreesState.floatValue) >= 0.02f) horizonRollDegreesState.floatValue = 0f
                        return
                    }

                    @Suppress("DEPRECATION")
                    val displayRotation = context.findHostActivity()
                        ?.windowManager?.defaultDisplay?.rotation ?: Surface.ROTATION_0
                    val screenGravity = when (displayRotation) {
                        Surface.ROTATION_90 -> gravityY to -gravityX
                        Surface.ROTATION_180 -> -gravityX to -gravityY
                        Surface.ROTATION_270 -> -gravityY to gravityX
                        else -> gravityX to gravityY
                    }
                    val error = HorizonLevelPolicy.nearestAxisErrorDegrees(
                        screenGravity.first,
                        screenGravity.second
                    ) ?: return
                    val filtered = levelFilter.filter(error, sample.timestamp)
                    if (kotlin.math.abs(filtered - horizonRollDegreesState.floatValue) >= 0.02f) {
                        horizonRollDegreesState.floatValue = filtered
                    }
                }
            }
            val sensorDelay = if (performanceModeState.value) {
                SensorManager.SENSOR_DELAY_UI
            } else {
                SensorManager.SENSOR_DELAY_GAME
            }
            sensorManager.registerListener(listener, levelSensor, sensorDelay)
            onDispose { sensorManager.unregisterListener(listener) }
        }
    }
    var zebraEnabled by remember { mutableStateOf(preferencesContext.getSharedPreferences("fujifilm_settings", 0).getBoolean("viewfinder_zebra_enabled", false)) }

    var batteryPercent by remember { mutableIntStateOf(-1) }
    var batteryCharging by remember { mutableStateOf(false) }
    var batterySaverEnabled by remember { mutableStateOf(false) }
    var measuredBatteryTempC by remember { mutableIntStateOf(-1) }
    var cameraClockText by remember {
        mutableStateOf(java.text.SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(java.util.Date()))
    }
    LaunchedEffect(Unit) {
        while (true) {
            cameraClockText = java.text.SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(java.util.Date())
            delay(1_000L)
        }
    }
    var batteryWarningState by remember { mutableStateOf(BatteryWarningState()) }
    var batteryLowBlinkOn by remember { mutableStateOf(true) }
    LaunchedEffect(batteryWarningState.blinking, batteryWarningState.showLowNotice) {
        if (batteryWarningState.blinking || batteryWarningState.showLowNotice) {
            while (true) {
                batteryLowBlinkOn = true
                delay(500L)
                batteryLowBlinkOn = false
                delay(500L)
            }
        } else {
            batteryLowBlinkOn = true
        }
    }
    DisposableEffect(context) {
        fun updateBattery(intent: Intent?) {
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val tempTenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
            if (tempTenths >= 0) measuredBatteryTempC = (tempTenths / 10f).roundToInt()
            batteryCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            if (level >= 0 && scale > 0) {
                batteryPercent = (level * 100f / scale).roundToInt().coerceIn(0, 100)
                batteryWarningState = updateBatteryWarningState(
                    previous = batteryWarningState,
                    batteryPercent = batteryPercent,
                    charging = batteryCharging
                )
            } else if (batteryCharging) {
                batteryWarningState = BatteryWarningState()
            }
        }
        val batteryReceiver = object : BroadcastReceiver() {
            override fun onReceive(receiverContext: Context?, intent: Intent?) {
                updateBattery(intent)
            }
        }
        val sticky = ContextCompat.registerReceiver(
            context,
            batteryReceiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        updateBattery(sticky)
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        fun updateBatterySaver() {
            batterySaverEnabled = runCatching { powerManager?.isPowerSaveMode == true }.getOrDefault(false)
        }
        val powerSaveReceiver = object : BroadcastReceiver() {
            override fun onReceive(receiverContext: Context?, intent: Intent?) { updateBatterySaver() }
        }
        ContextCompat.registerReceiver(
            context, powerSaveReceiver,
            IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        updateBatterySaver()
        onDispose {
            runCatching { context.unregisterReceiver(batteryReceiver) }
            runCatching { context.unregisterReceiver(powerSaveReceiver) }
        }
    }

    var hasCam by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { hasCam = it }
    LaunchedEffect(Unit) {
        if (!hasCam) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    val appPrefs = remember(preferencesContext) { preferencesContext.getSharedPreferences("fujifilm_settings", 0) }
    // Standard camera viewfinder intentionally has no composition grid.
    // X-Pro 3 owns its fixed 3x3 reference grid in XPro3ModeUi.
    var livePhotoEnabled by remember {
        mutableStateOf(appPrefs.getBoolean("live_photo_enabled", false))
    }
    var nativeImageProcessingEnabled by remember {
        mutableStateOf(appPrefs.getBoolean("native_image_processing_enabled", false) && !livePhotoEnabled)
    }
    LaunchedEffect(livePhotoEnabled) {
        appPrefs.edit().putBoolean("live_photo_enabled", livePhotoEnabled).apply()
    }
    LaunchedEffect(nativeImageProcessingEnabled) {
        appPrefs.edit()
            .putBoolean("native_image_processing_enabled", nativeImageProcessingEnabled)
            .apply()
    }
    var lensCorrectionEnabled by remember {
        mutableStateOf(appPrefs.getBoolean("lens_correction_enabled", true))
    }
    // Camera chrome remains visible until the user changes the display mode.
    var lcdDisplayMode by remember { mutableStateOf(CameraLcdDisplayMode.STANDARD) }
    val zebraOverlayEnabledState = rememberUpdatedState(
        lcdDisplayMode == CameraLcdDisplayMode.FULL_INFO ||
            (lcdDisplayMode == CameraLcdDisplayMode.STANDARD && zebraEnabled)
    )
    val hudVisible = lcdDisplayMode != CameraLcdDisplayMode.CLEAN
    val dispReducedMotion = remember(context) { AnimaT.isSystemReducedMotion(context) }
    val dispOsdAlpha = remember { Animatable(1f) }
    var dispTransitionInProgress by remember { mutableStateOf(false) }

    fun cycleDispDisplayMode() {
        if (dispTransitionInProgress) return
        if (dispReducedMotion || performanceMode) {
            lcdDisplayMode = lcdDisplayMode.next()
            return
        }
        scope.launch {
            dispTransitionInProgress = true
            try {
                dispOsdAlpha.animateTo(0f, tween(75, easing = FastOutSlowInEasing))
                lcdDisplayMode = lcdDisplayMode.next()
                dispOsdAlpha.animateTo(1f, tween(135, easing = FastOutSlowInEasing))
            } finally {
                withContext(NonCancellable) {
                    dispOsdAlpha.snapTo(1f)
                    dispTransitionInProgress = false
                }
            }
        }
    }
    var proHudShowEv by remember { mutableStateOf(appPrefs.getBoolean("pro_hud_show_ev", true)) }
    var proHudShowShutter by remember { mutableStateOf(appPrefs.getBoolean("pro_hud_show_shutter", true)) }
    var proHudShowIso by remember { mutableStateOf(appPrefs.getBoolean("pro_hud_show_iso", true)) }
    var proHudShowFocus by remember { mutableStateOf(appPrefs.getBoolean("pro_hud_show_focus", true)) }
    var proHudShowWhiteBalance by remember { mutableStateOf(appPrefs.getBoolean("pro_hud_show_white_balance", true)) }
    var mode by remember { mutableStateOf("Pro") }
    LaunchedEffect(Unit) { appPrefs.edit().putString("camera_mode", "Pro").apply() }
    var burstMode by remember { mutableStateOf(false) }
    var burstStopRequested by remember { mutableStateOf(false) }
    var burstFrameCount by remember { mutableIntStateOf(0) }
    var burstSessionJob by remember { mutableStateOf<Job?>(null) }
    var hdrBracketMode by remember {
        mutableStateOf(appPrefs.getBoolean("hdr_bracketing_enabled", false))
    }
    var focusBracketMode by remember {
        mutableStateOf(appPrefs.getBoolean("focus_bracketing_enabled", false))
    }
    var bracketCaptureActive by remember { mutableStateOf(false) }
    var bracketCompletedFrames by remember { mutableIntStateOf(0) }
    LaunchedEffect(hdrBracketMode, focusBracketMode) {
        appPrefs.edit()
            .putBoolean("hdr_bracketing_enabled", hdrBracketMode)
            .putBoolean("focus_bracketing_enabled", focusBracketMode)
            .apply()
    }
    LaunchedEffect(burstMode) {
        appPrefs.edit().putBoolean("burst_capture_mode_enabled", burstMode).apply()
    }
    var front by remember { mutableStateOf(appPrefs.getBoolean("camera_front_facing", false)) }
    var illuminationMode by remember {
        mutableStateOf(
            appPrefs.getString("camera_illumination_mode", null)
                ?.takeIf { it in setOf("off", "pulse", "continuous") }
                ?: if (appPrefs.getInt("camera_flash_mode", ImageCapture.FLASH_MODE_OFF) == ImageCapture.FLASH_MODE_ON) {
                    "continuous"
                } else {
                    "off"
                }
        )
    }
    val torchEnabled = illuminationMode == "continuous"
    val flashPulseEnabled = illuminationMode == "pulse"
    var timerSec by remember { mutableIntStateOf(appPrefs.getInt("camera_timer_seconds", 0).coerceIn(0, 10)) }
    var timerMenuVisible by remember { mutableStateOf(false) }
    var previewHudHidden by remember { mutableStateOf(false) }
    DisposableEffect(appPrefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { shared, key ->
            when (key) {
                "camera_illumination_mode" -> {
                    illuminationMode = shared?.getString(key, "off")
                        ?.takeIf { it in setOf("off", "pulse", "continuous") } ?: "off"
                }
                "camera_timer_seconds" -> {
                    timerSec = (shared?.getInt(key, 0) ?: 0).coerceIn(0, 10)
                }
            }
        }
        appPrefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { appPrefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    var countdown by remember { mutableIntStateOf(0) }
    var focusReticleVisible by remember { mutableStateOf(false) }
    var focusReticleX by remember { mutableFloatStateOf(0.5f) }
    var focusReticleY by remember { mutableFloatStateOf(0.5f) }
    var focusReticleGeneration by remember { mutableIntStateOf(0) }
    fun showFocusReticle(x: Float, y: Float) {
        focusReticleX = x.coerceIn(0.04f, 0.96f)
        focusReticleY = y.coerceIn(0.04f, 0.96f)
        focusReticleVisible = true
        focusReticleGeneration++
        val requestId = focusReticleGeneration
        scope.launch {
            delay(1_050L)
            if (focusReticleGeneration == requestId) focusReticleVisible = false
        }
    }
    var showQuick by remember { mutableStateOf(false) }
    var selectedCameraInterface by remember {
        mutableStateOf(
            CameraInterfaceMode.fromPreference(appPrefs.getString("camera_interface_mode", null))
                ?: when {
                    appPrefs.getBoolean("xhalf_film_mode_enabled", false) -> CameraInterfaceMode.X_HALF_FILM
                    appPrefs.getBoolean("xhalf_mode_enabled", false) ||
                        appPrefs.getBoolean("half_mode_enabled", false) -> CameraInterfaceMode.X_HALF
                    appPrefs.getBoolean("xpro3_mode_enabled", false) -> CameraInterfaceMode.X_PRO_3
                    else -> CameraInterfaceMode.STANDARD
                }
        )
    }
    val xHalfFilmModeEnabled = selectedCameraInterface == CameraInterfaceMode.X_HALF_FILM
    val xHalfModeEnabled = selectedCameraInterface == CameraInterfaceMode.X_HALF ||
        xHalfFilmModeEnabled
    val xPro3ModeEnabled = selectedCameraInterface == CameraInterfaceMode.X_PRO_3
    val xHalfPhysicalLandscape = DeviceRotationPolicy.isLandscapeCaptureRotation(targetRotation)
    val xHalfFrameLandscape = XHalfModePolicy.frameIsLandscapeForPhysicalRotation(xHalfPhysicalLandscape)
    // X Half keeps one portrait 3:4 live viewfinder inside the landscape-locked app.
    // Physical grip changes the still-image orientation via ImageCapture.targetRotation,
    // not the Preview/ViewPort geometry, so rotating the handset never rotates the HUD.
    val cameraViewportKey = (
        (if (xHalfModeEnabled) XHalfModePolicy.OUTPUT_HEIGHT_OVER_WIDTH
        else aspectRatioForOrientation(ratioIdx, isLandscape)) * 1000f
    ).roundToInt() to initialDeviceRotation
    val manualSensorAdjustmentsAllowed = XHalfModePolicy.allowsManualExposureControls(xHalfFilmModeEnabled)
    var showInterfaceMenu by remember { mutableStateOf(false) }
    var interfaceTransitionMessage by remember { mutableStateOf("") }
    var interfaceTransitionIrisVisible by remember { mutableStateOf(false) }
    var interfaceTransitionTextVisible by remember { mutableStateOf(false) }
    var interfaceTransitionTarget by remember { mutableStateOf<CameraInterfaceMode?>(null) }
    LaunchedEffect(selectedCameraInterface) {
        appPrefs.edit()
            .putString("camera_interface_mode", selectedCameraInterface.preferenceValue)
            .putBoolean("xpro3_mode_enabled", xPro3ModeEnabled)
            .putBoolean("xhalf_mode_enabled", xHalfModeEnabled)
            .putBoolean("xhalf_film_mode_enabled", xHalfFilmModeEnabled)
            .putBoolean("half_mode_enabled", false)
            .apply()
    }
    var zoomSel by remember { mutableFloatStateOf(if (xHalfModeEnabled) XHalfModePolicy.lockedZoomRatio() else appPrefs.getFloat("camera_zoom_ratio", 1f)) }
    // Only CameraX-openable public camera IDs are candidates for independent tele routing.
    var zoomPreferredCameraId by remember { mutableStateOf<String?>(null) }
    var zoomDefaultCameraId by remember { mutableStateOf<String?>(null) }
    var zoomCameraLensOptions by remember { mutableStateOf(emptyList<ZoomCameraLensOption>()) }
    val previewFpsEstimator = remember { PreviewFpsEstimator() }
    var measuredPreviewFps by remember { mutableFloatStateOf(Float.NaN) }
    var previewFpsTarget by remember { mutableFloatStateOf(Float.NaN) }
    LaunchedEffect(Unit) {
        previewFpsEstimator.reset()
        measuredPreviewFps = Float.NaN
        // Keep the legacy preference aligned with the fixed 30 FPS preview policy.
        if (appPrefs.getString("preview_fps_mode", null) != "30") {
            appPrefs.edit().putString("preview_fps_mode", "30").apply()
        }
    }
    var actualZoomRatio by remember { mutableFloatStateOf(zoomSel) }
    var zoomFromCaptureResult by remember { mutableFloatStateOf(Float.NaN) }
    var zoomRestoreExpectedCameraRatio by remember { mutableFloatStateOf(Float.NaN) }
    var zoomRestoreBindGeneration by remember { mutableIntStateOf(-1) }
    var zoomRestoreInteractionGeneration by remember { mutableIntStateOf(-1) }
    var zoomRestorePending by remember { mutableStateOf(false) }
    var digitalZoomCropScale by remember { mutableFloatStateOf(1f) }
    val digitalZoomCropScaleState = rememberUpdatedState(digitalZoomCropScale)
    val zoomDisplayValue by animateFloatAsState(
        targetValue = actualZoomRatio,
        animationSpec = tween(durationMillis = if (performanceMode) 90 else 120, easing = FastOutSlowInEasing),
        label = "zoom OSD interpolation"
    )
    val zoomBarDrawRatio = remember { mutableFloatStateOf(zoomSel) }
    val zoomBarRequests = remember { Channel<Pair<Float, Boolean>>(Channel.CONFLATED) }
    // Internal generation token for camera zoom transactions; retained independently of UI bars.
    val zoomInteractionGeneration = remember { intArrayOf(0) }
    val zoomSliderCommitJob = remember { arrayOfNulls<kotlinx.coroutines.Job>(1) }
    LaunchedEffect(actualZoomRatio) {
        zoomBarDrawRatio.floatValue = actualZoomRatio
    }

    var zoomButtonsSwapped by remember {
        mutableStateOf(appPrefs.getString("zoom_buttons_mode", "standard") == "swapped")
    }
    var previewBoundsText by remember { mutableStateOf("unmeasured") }
    val previewBoundsTextState = rememberUpdatedState(previewBoundsText)
    var previewTransformText by remember { mutableStateOf("unmeasured") }
    val previewTransformTextState = rememberUpdatedState(previewTransformText)
    DisposableEffect(appPrefs) {
        val preferenceListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { preferences, key ->
            when (key) {
                "zoom_buttons_mode" -> zoomButtonsSwapped = preferences?.getString(key, "standard") == "swapped"
            }
        }
        appPrefs.registerOnSharedPreferenceChangeListener(preferenceListener)
        onDispose { appPrefs.unregisterOnSharedPreferenceChangeListener(preferenceListener) }
    }
    val zoomHoldDirection = remember { intArrayOf(0) }
    var zoomAnimationJob by remember { mutableStateOf<Job?>(null) }
    var zoomAnimationActive by remember { mutableStateOf(false) }
    val zoomAnimationGeneration = remember { intArrayOf(0) }
    var zoomBarInteractionActive by remember { mutableStateOf(false) }
    var zoomInteractionReleaseJob by remember { mutableStateOf<Job?>(null) }

    fun beginZoomBarInteraction() {
        zoomInteractionReleaseJob?.cancel()
        zoomInteractionReleaseJob = null
        zoomBarInteractionActive = true
    }

    fun finishZoomBarInteractionSoon() {
        zoomInteractionReleaseJob?.cancel()
        zoomInteractionReleaseJob = scope.launch {
            // A final crop command and its state update must settle before a lens rebind
            // tears down the current CameraX Preview surface.
            delay(180L)
            zoomBarInteractionActive = false
            zoomInteractionReleaseJob = null
        }
    }

    var lensTransitionVisible by remember { mutableStateOf(false) }
    var lensTransitionLabel by remember { mutableStateOf("") }
    var metering by remember { mutableIntStateOf(appPrefs.getInt("camera_metering_index", 0).coerceIn(0, 3)) }
    // Ultra HDR is hidden from the UI. Keep the legacy camera path but start disabled.
    var ultraHdr by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appPrefs.edit().putBoolean("ultra_hdr_enabled", false).apply() }
    LaunchedEffect(Unit) { appPrefs.edit().remove("camera_stabilization_enabled").remove("icon_rotation_enabled").apply() }
    var renderEngine by remember { mutableStateOf(appPrefs.getString("camera_render_engine", "Performance") ?: "Performance") }
    var proSel by remember { mutableStateOf(appPrefs.getString("pro_selected_control", null)?.takeUnless { it == "AUTO" || it == "AF" }) }
    var proAfMode by remember {
        mutableStateOf(
            appPrefs.getString("pro_af_mode", "AF-S")?.takeIf { it in setOf("AF-S", "AF-C", "MF") } ?: "AF-S"
        )
    }
    val proAfModeState = rememberUpdatedState(proAfMode)
    var touchAfEnabled by remember { mutableStateOf(appPrefs.getBoolean("pro_touch_af_enabled", true)) }
    LaunchedEffect(touchAfEnabled) { appPrefs.edit().putBoolean("pro_touch_af_enabled", touchAfEnabled).apply() }
    BackHandler(enabled = proSel != null && mode == "Pro") {
        android.util.Log.i("FUJI_PRO_SCALE", "BACK source=system selected=$proSel")
        proSel = null
    }
    var proAdjustmentContent: (@Composable (Modifier) -> Unit)? = null
    var focusLocked by remember { mutableStateOf(false) }
    var aeLocked by remember { mutableStateOf(false) }
    var focusLockRequestGeneration by remember { mutableIntStateOf(0) }
    fun invalidatePendingFocusLock(activeCamera: Camera? = null) {
        focusLockRequestGeneration++
        focusLocked = false
        aeLocked = false
        activeCamera?.let { cameraToUnlock ->
            runCatching { applyCameraAfAeLock(cameraToUnlock, locked = false) }
        }
    }
    var manualIsoEnabled by remember { mutableStateOf(appPrefs.getBoolean("pro_manual_iso_enabled", false)) }
    var manualShutterEnabled by remember { mutableStateOf(appPrefs.getBoolean("pro_manual_shutter_enabled", false)) }
    var manualColorTempEnabled by remember { mutableStateOf(appPrefs.getBoolean("pro_manual_wb_enabled", false)) }
    var manualColorTemp by remember { mutableIntStateOf(appPrefs.getInt("pro_manual_wb_kelvin", 5200).coerceIn(2000, 10000)) }
    var shutterButtonBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var filterDialogVisible by remember { mutableStateOf(false) }
    var nightShotTonePadVisible by remember { mutableStateOf(false) }
    var activeFilter by remember { mutableStateOf(preferencesContext.getSharedPreferences("fujifilm_settings", 0).getString("selected_filter", "None") ?: "None") }
    var suppliedCameraLookPackAvailable by remember(context) { mutableStateOf(false) }
    var lightUi by remember { mutableStateOf(appPrefs.getBoolean("camera_light_ui_enabled", false)) }
    var customLutCatalogRevision by remember(context) { mutableIntStateOf(0) }
    DisposableEffect(context) {
        val contentPreferences = context.getSharedPreferences("fujifilm_contents", Context.MODE_PRIVATE)
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "camera_lut_catalog_revision") {
                customLutCatalogRevision += 1
            }
        }
        contentPreferences.registerOnSharedPreferenceChangeListener(listener)
        onDispose {
            contentPreferences.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }
    val activeImportedCameraLuts = remember(context, customLutCatalogRevision) {
        loadCustomCameraLuts(context, activeOnly = true)
            .filterNot { it.category.startsWith("RAW/Log", ignoreCase = true) }
    }
    val importedCameraFilterPresets = remember(activeImportedCameraLuts) {
        activeImportedCameraLuts.map { look -> customCameraLutPreset(look.id) to look.name }
    }
    val camera310FilterPresets = remember(context, suppliedCameraLookPackAvailable, importedCameraFilterPresets) {
        val builtIn = builtInCameraLookPresetDefinitions
            .filter { definition ->
                suppliedCameraLookLutIndex(definition.id) == null || suppliedCameraLookPackAvailable
            }
            .map { definition ->
                val presetId = builtInCameraLookPreset(definition.id)
                presetId to cameraLookDisplayName(context, presetId)
            }
        mergeCameraLookPresetsPreferImported(builtIn, importedCameraFilterPresets)
    }
    val xPro3CustomFilterPresets = remember(activeImportedCameraLuts) {
        activeImportedCameraLuts.filter { look ->
            XPro3ModePolicy.isFujifilmLook(look.id, look.name) ||
                XPro3ModePolicy.isFujifilmLook(look.id, look.category)
        }.map { look -> customCameraLutPreset(look.id) to look.name }
    }
    val xPro3FilterPresets = remember(camera310FilterPresets, xPro3CustomFilterPresets) {
        listOf("None" to "Original") + mergeCameraLookPresetsPreferImported(
            builtIn = XPro3ModePolicy.visibleFujifilmLooks(camera310FilterPresets),
            imported = xPro3CustomFilterPresets
        )
    }
    val xHalfFilterPresets = remember(xPro3FilterPresets) {
        XHalfModePolicy.visibleFilters(xPro3FilterPresets)
    }
    LaunchedEffect(
        xPro3ModeEnabled,
        activeFilter,
        camera310FilterPresets,
        xPro3FilterPresets,
        importedCameraFilterPresets,
        xPro3CustomFilterPresets
    ) {
        val replacementCatalog = if (xPro3ModeEnabled) {
            xPro3CustomFilterPresets
        } else {
            importedCameraFilterPresets
        }
        if (activeFilter.startsWith("camera_lut:") &&
            replacementCatalog.none { it.first == activeFilter }
        ) {
            activeFilter = "None"
            preferencesContext.getSharedPreferences("fujifilm_settings", Context.MODE_PRIVATE)
                .edit().putString("selected_filter", "None").apply()
            return@LaunchedEffect
        }
        val selectedName = cameraLookDisplayName(context, activeFilter)
        val replacement = findImportedCameraLookReplacement(selectedName, replacementCatalog)
        if (replacement != null && replacement != activeFilter) {
            activeFilter = replacement
            preferencesContext.getSharedPreferences("fujifilm_settings", Context.MODE_PRIVATE)
                .edit().putString("selected_filter", replacement).apply()
            return@LaunchedEffect
        }
        if (xPro3ModeEnabled && xPro3FilterPresets.none { it.first == activeFilter }) {
            activeFilter = "None"
            preferencesContext.getSharedPreferences("fujifilm_settings", Context.MODE_PRIVATE)
                .edit().putString("selected_filter", "None").apply()
        }
    }
    var filterPreviewSourceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val fallbackFilterPreviewBitmap = remember(context) { createFilmLookPreviewSample(context) }
    val shutterEffectProgress = remember { Animatable(0f) }
    // Persistent last-good camera frame is separate from the temporary LunaNova/Night
    // processing freeze, which is cleared when its animation completes.
    var lastGoodPreviewBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var frozenPreviewBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var previewFreezeEffect by remember { mutableStateOf("off") }
    var previewFreezeVisible by remember { mutableStateOf(false) }
    val previewFreezeAlpha = remember { Animatable(0f) }
    val previewEffectPosition = remember { Animatable(-0.35f) }
    val novaActivationProgress = remember { Animatable(1f) }
    var previewEffectBloom by remember { mutableStateOf(false) }
    val previewFreezeBlockInteraction = remember { MutableInteractionSource() }
    var isProcessing by remember { mutableStateOf(false) }
    val isProcessingState = rememberUpdatedState(isProcessing)
    // Keep the CameraGraph bound from request submission through the complete image export.
    var captureSubmissionInFlight by remember { mutableStateOf(false) }
    var capturePipelineInFlight by remember { mutableStateOf(false) }
    // A closed CameraX graph can cancel every queued burst request before AI/fusion starts.
    // Recover and retry one complete Nova/Night Shot request only after a new graph is bound.
    var cameraGraphRecoveryRetryPending by remember { mutableStateOf(false) }
    var cameraGraphRecoveryRetryUsed by remember { mutableStateOf(false) }
    var cameraGraphRecoveryRetryDispatching by remember { mutableStateOf(false) }
    var cameraGraphRecoveryRetrySignature by remember { mutableStateOf("") }
    var cameraGraphRecoveryStartGeneration by remember { mutableIntStateOf(-1) }
    var livePhotoCaptureInProgress by remember { mutableStateOf(false) }
    var processingProgress by remember { mutableIntStateOf(0) }
    var noiseReductionProgress by remember { mutableIntStateOf(0) }
    var processingLabel by remember { mutableStateOf("") }
    var processingEtaSeconds by remember { mutableIntStateOf(-1) }
    var multiFrameHoldActive by remember { mutableStateOf(false) }
    var multiFrameRenderStarted by remember { mutableStateOf(false) }
    var multiFrameCapturedFrames by remember { mutableIntStateOf(0) }
    var multiFrameTargetFrames by remember { mutableIntStateOf(5) }
    var processingElapsedSeconds by remember { mutableIntStateOf(0) }
    var thermalStatusCode by remember { mutableIntStateOf(thermalStatus) }
    val thermalStatusState = rememberUpdatedState(thermalStatusCode)
    LaunchedEffect(thermalStatus) {
        thermalStatusCode = thermalStatus
    }
    // Migrate all older LunaNova selections to the single Luna Nova 1 model.
    var lunaNovaMode by remember {
        mutableStateOf(
            LunaNovaCapturePolicy.normalizeMode(
                appPrefs.getString("lunanova_mode", appPrefs.getString("lunadream_mode", "off"))
            )
        )
    }
    LaunchedEffect(lunaNovaMode) {
        appPrefs.edit().putString("lunanova_mode", lunaNovaMode).remove("lunadream_mode").apply()
    }
    LaunchedEffect(Unit) {
        val filterPrefs = preferencesContext.getSharedPreferences("fujifilm_settings", Context.MODE_PRIVATE)
        val storedFilter = filterPrefs.getString("selected_filter", "None") ?: "None"
        val suppliedPackAvailable = withContext(Dispatchers.IO) {
            hasSuppliedCameraLookLutPack(context)
        }
        suppliedCameraLookPackAvailable = suppliedPackAvailable
        val activeCustomPresets = withContext(Dispatchers.IO) {
            activeCustomCameraLutIds(context)
        }.map(::customCameraLutPreset).toSet()
        val activeLegacyPresets = builtInCameraLookPresetDefinitions
            .filter { definition ->
                suppliedCameraLookLutIndex(definition.id) == null || suppliedPackAvailable
            }
            .map { builtInCameraLookPreset(it.id) }
            .toSet()
        val activePackedPresets = if (hasBuiltInCameraLutPack(context)) {
            builtInCameraLutDefinitions.map { builtInCameraLutPreset(it.id) }.toSet()
        } else {
            emptySet()
        }
        val validStoredPresets = activeCustomPresets + activeLegacyPresets + activePackedPresets
        if (storedFilter != "None" && storedFilter !in validStoredPresets) {
            filterPrefs.edit().putString("selected_filter", "None").apply()
            activeFilter = "None"
        }
        val legacyCount = activeLegacyPresets.size
        val packPresent = hasBuiltInCameraLutPack(context)
        val suppliedCount = if (suppliedPackAvailable) 23 else 0
        val catalogDiagnostic =
            "BUILT_IN_LOOK_CATALOG_READY catalog_loaded=$legacyCount/${builtInCameraLookPresetDefinitions.size} " +
                "supplied_luts=$suppliedCount/23 supplied_pack=$suppliedPackAvailable lut_pack41=$packPresent"
        android.util.Log.i("FUJI_FILTER", catalogDiagnostic)
        CrashContextDiagnostics.recordUiEvent(catalogDiagnostic)
        if (!suppliedPackAvailable) {
            android.util.Log.w(
                "FUJI_FILTER",
                "Supplied camera-look pack is absent; 23 supplied looks are hidden instead of appearing selectable but doing nothing."
            )
        }
    }
    LaunchedEffect(Unit) {
        appPrefs.edit()
            .remove("hdmp_render_profile")
            .remove("hdmp_output_mp")
            .putBoolean("uhd_capture_enabled", false)
            .putBoolean("fhd_capture_enabled", false)
            .putBoolean("uhd_plus_capture_enabled", false)
            .apply()
    }
    LaunchedEffect(isProcessing) {
        if (isProcessing) {
            val startedAt = SystemClock.elapsedRealtime()
            processingElapsedSeconds = 0
            while (isProcessing) {
                processingElapsedSeconds =
                    ((SystemClock.elapsedRealtime() - startedAt) / 1_000L).toInt().coerceAtLeast(0)
                delay(1_000L)
            }
        } else {
            processingElapsedSeconds = 0
        }
    }
    LaunchedEffect(lunaNovaMode, dispReducedMotion) {
        if (lunaNovaMode == "off") {
            novaActivationProgress.snapTo(1f)
        } else if (dispReducedMotion) {
            novaActivationProgress.snapTo(1f)
        } else {
            novaActivationProgress.snapTo(0f)
            novaActivationProgress.animateTo(
                1f,
                animationSpec = tween(durationMillis = 600, easing = LinearEasing)
            )
        }
    }
    LaunchedEffect(previewFreezeEffect, isProcessing) {
        val activeEffect = previewFreezeEffect
        if (activeEffect == "off") {
            previewFreezeVisible = false
            previewEffectBloom = false
            previewFreezeAlpha.snapTo(0f)
            return@LaunchedEffect
        }
        if (!isProcessing) {
            previewEffectBloom = true
            previewFreezeAlpha.animateTo(
                1f,
                animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
            )
            delay(300L)
            previewEffectBloom = false
            previewFreezeAlpha.animateTo(
                0f,
                animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing)
            )
            previewFreezeVisible = false
            frozenPreviewBitmap = null
            previewFreezeEffect = "off"
            return@LaunchedEffect
        }
        previewFreezeVisible = true
        previewFreezeAlpha.snapTo(0f)
        previewFreezeAlpha.animateTo(
            1f,
            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
        )
        val passDuration = if (activeEffect == "night") 6_500 else 8_500
        while (isProcessing && previewFreezeEffect == activeEffect) {
            previewEffectPosition.snapTo(-0.35f)
            previewEffectPosition.animateTo(
                1.35f,
                animationSpec = tween(durationMillis = passDuration, easing = LinearEasing)
            )
        }
    }
    LaunchedEffect(Unit) {
        // MainActivity owns the single PowerManager thermal listener. This loop only
        // refreshes battery temperature; it no longer polls/duplicates thermal state.
        while (true) {
            val batteryIntent = runCatching {
                context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            }.getOrNull()
            val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
            if (tempTenths >= 0) measuredBatteryTempC = (tempTenths / 10f).roundToInt()
            delay(5_000L)
        }
    }
    // EV is a command value. Do not overwrite it with delayed per-frame Camera2 results.
    var evIndex by remember { mutableIntStateOf(appPrefs.getInt("pro_ev_index", 0)) }
    val evDragPositionState = remember { mutableFloatStateOf(evIndex.toFloat()) }
    val pendingEvIndex = remember { intArrayOf(evIndex) }
    val lastEvCommandAtMs = remember { longArrayOf(0L) }
    var evCommandJob by remember { mutableStateOf<Job?>(null) }
    val evDisplayIndex by animateFloatAsState(
        targetValue = evIndex.toFloat(),
        animationSpec = spring(dampingRatio = 0.82f, stiffness = if (performanceMode) 720f else 520f),
        label = "EV OSD pointer interpolation"
    )
    var evHoldDirection by remember { mutableIntStateOf(0) }
    // Capture metadata always keeps the newest Camera2 sensor value. UI text/fractions are
    // separate holders and are published at a bounded rate so one AE update does not rebuild
    // the full CameraScreen/Compose tree.
    val latestCamera2Iso = remember { java.util.concurrent.atomic.AtomicInteger(0) }
    val latestCamera2ShutterNs = remember { java.util.concurrent.atomic.AtomicLong(0L) }
    val cameraUiIsoText = remember { mutableStateOf("ISO AUTO") }
    val cameraUiShutterText = remember { mutableStateOf("AUTO") }
    val cameraUiIsoFraction = remember { mutableFloatStateOf(0.5f) }
    val cameraUiShutterFraction = remember { mutableFloatStateOf(0.5f) }
    val cameraUiIsoRange = remember {
        java.util.concurrent.atomic.AtomicReference<android.util.Range<Int>?>(null)
    }
    val cameraUiShutterRange = remember {
        java.util.concurrent.atomic.AtomicReference<android.util.Range<Long>?>(null)
    }
    var apertureValue by remember { mutableFloatStateOf(0f) }
    var camera2Inventory by remember { mutableStateOf(emptyList<CamDetails>()) }
    var activeCameraDetails by remember { mutableStateOf<CamDetails?>(null) }
    var activePhysicalCameraDetails by remember { mutableStateOf(emptyList<CamDetails>()) }
    var activePhysicalCameraId by remember { mutableStateOf<String?>(null) }
    var manualExposure by remember { mutableStateOf(appPrefs.getBoolean("pro_manual_exposure_enabled", false)) }
    var manualIso by remember { mutableIntStateOf(appPrefs.getInt("pro_manual_iso", 400).coerceAtLeast(50)) }
    var manualShutterNs by remember {
        mutableLongStateOf(
            clampCameraShutterExposureNs(
                appPrefs.getLong("pro_manual_shutter_ns", 10_000_000L)
                    .coerceAtLeast(1_000_000L)
            )
        )
    }
    var manualFocus by remember { mutableFloatStateOf(appPrefs.getFloat("pro_manual_focus", 0f).coerceAtLeast(0f)) }
    val manualFocusDrawPositionState = remember { mutableFloatStateOf(0f) }
    val pendingManualFocusValue = remember { floatArrayOf(manualFocus) }
    var lastManualFocusCommandAtMs by remember { mutableLongStateOf(0L) }
    var manualFocusCommandJob by remember { mutableStateOf<Job?>(null) }
    var manualFocusDragActive by remember { mutableStateOf(false) }
    val manualFocusState = rememberUpdatedState(manualFocus)
    val focusLockedState = rememberUpdatedState(focusLocked)
    var milkyWayInfinityFocusEnabled by remember { mutableStateOf(false) }
    var peakPoints by remember { mutableStateOf(emptyList<Offset>()) }
    var zebraPoints by remember { mutableStateOf(emptyList<Offset>()) }
    var lastUri by remember { mutableStateOf<Uri?>(null) }
    var latestAlbumThumbnail by remember {
        mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null)
    }
    var thumbnailRequestKey by remember { mutableIntStateOf(0) }
    fun queryLatestGalleryPhoto(): Uri? {
        val projection = arrayOf(MediaStore.Images.Media._ID)
        val selection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            "${MediaStore.Images.Media.RELATIVE_PATH} LIKE ?"
        } else null
        val selectionArgs = if (selection != null) arrayOf("Pictures/FujifilmMode%") else null
        return runCatching {
            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                MediaStore.Images.Media.DATE_ADDED + " DESC"
            )?.use { cursor ->
                if (cursor.moveToFirst()) ContentUris.withAppendedId(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cursor.getLong(0)
                ) else null
            }
        }.getOrNull()
    }
    fun openLatestPhotoInNativeGallery() {
        val uri = lastUri ?: queryLatestGalleryPhoto()
        if (uri == null) {
            onOpenAlbum(null)
            return
        }
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "image/jpeg")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            // Open with Android's preferred image viewer/gallery first.
            context.startActivity(viewIntent)
        }.onFailure { directFailure ->
            runCatching {
                context.startActivity(Intent.createChooser(viewIntent, "Xem ảnh gần nhất"))
            }.onFailure { chooserFailure ->
                android.util.Log.w(
                    "FUJI_ALBUM",
                    "Native image viewer unavailable; opening in-app album",
                    chooserFailure
                )
                directFailure.addSuppressed(chooserFailure)
                onOpenAlbum(uri)
            }
        }
    }
    LaunchedEffect(isProcessing, lastUri, thumbnailRequestKey) {
        if (isProcessing || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return@LaunchedEffect

        // Resolve the exact image URI captured by this session; only query MediaStore
        // when this screen has not published a capture URI yet.
        val targetUri = lastUri ?: withContext(Dispatchers.IO) { queryLatestGalleryPhoto() }
        if (targetUri == null) return@LaunchedEffect

        var thumbnail: android.graphics.Bitmap? = null
        repeat(4) { attempt ->
            if (thumbnail == null) {
                thumbnail = runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.loadThumbnail(targetUri, Size(160, 160), null)
                    }
                }.getOrNull()
            }
            // MediaStore can take a short moment to expose the final item after IS_PENDING=0.
            if (thumbnail == null && attempt < 3) delay(110L)
        }

        val loaded = thumbnail
        if (loaded != null && !isProcessing && (lastUri == null || lastUri == targetUri)) {
            latestAlbumThumbnail = loaded.asImageBitmap()
            if (lastUri == null) lastUri = targetUri
            android.util.Log.d("FUJI_THUMBNAIL", "Gallery thumbnail refreshed uri=$targetUri")
        } else if (loaded == null) {
            android.util.Log.w("FUJI_THUMBNAIL", "Could not load gallery thumbnail uri=$targetUri")
        }
    }

    var captureTimestampForThumbnail by remember { mutableLongStateOf(0L) }
    var captureStartedRealtimeForThumbnail by remember { mutableLongStateOf(0L) }
    var thumbnailLatencyRecordedForCapture by remember { mutableLongStateOf(0L) }
    var aeLockedAtCapture by remember { mutableStateOf(false) }
    var afLockedAtCapture by remember { mutableStateOf(false) }
    var hudRecompositionsAtCapture by remember { mutableLongStateOf(0L) }
    var zoomRecompositionsAtCapture by remember { mutableLongStateOf(0L) }
    var droppedFrameReportsAtCapture by remember { mutableLongStateOf(0L) }
    var thumb by remember { mutableStateOf<ImageBitmap?>(null) }
    var camera by remember { mutableStateOf<Camera?>(null) }

    LaunchedEffect(xHalfModeEnabled, camera) {
        if (!xHalfModeEnabled) return@LaunchedEffect
        val lockedZoom = XHalfModePolicy.lockedZoomRatio()
        zoomPreferredCameraId = null
        zoomSel = lockedZoom
        zoomBarDrawRatio.floatValue = lockedZoom
        actualZoomRatio = lockedZoom
        digitalZoomCropScale = lockedZoom
        zoomRestorePending = false
        zoomInteractionGeneration[0]++
        appPrefs.edit().putFloat("camera_zoom_ratio", lockedZoom).apply()
        runCatching { camera?.cameraControl?.setZoomRatio(lockedZoom) }
            .onFailure { android.util.Log.w("FUJI_XHALF", "Could not apply fixed 1x CameraX zoom", it) }
    }

    fun applyEvCommandNow(index: Int, persist: Boolean) {
        val active = camera
        val range = active?.cameraInfo?.exposureState?.exposureCompensationRange
        val safeIndex = range?.let { index.coerceIn(it.lower, it.upper) } ?: index
        pendingEvIndex[0] = safeIndex
        if (active != null) {
            runCatching { active.cameraControl.setExposureCompensationIndex(safeIndex) }
                .onFailure { android.util.Log.w("FUJI_EV", "Could not apply EV index=$safeIndex", it) }
        }
        lastEvCommandAtMs[0] = SystemClock.elapsedRealtime()
        if (persist) {
            // Publish one stable camera/UI value only after the drag ends.
            evIndex = safeIndex
            evDragPositionState.floatValue = safeIndex.toFloat()
            manualExposure = false
            appPrefs.edit().putInt("pro_ev_index", safeIndex).apply()
            CrashContextDiagnostics.recordUiEvent("EV_DRAG_COMMIT index=$safeIndex")
        }
    }
    fun queueEvCommand(index: Int, visualIndex: Float = index.toFloat()) {
        pendingEvIndex[0] = index
        evDragPositionState.floatValue = visualIndex.takeIf { it.isFinite() } ?: index.toFloat()
        val elapsed = SystemClock.elapsedRealtime() - lastEvCommandAtMs[0]
        val waitMs = (Tuning.CAMERA_SLIDER_COMMAND_INTERVAL_MS - elapsed).coerceAtLeast(0L)
        if (waitMs == 0L) {
            evCommandJob?.cancel()
            evCommandJob = null
            applyEvCommandNow(index, persist = false)
        } else if (evCommandJob?.isActive != true) {
            evCommandJob = scope.launch {
                delay(waitMs)
                applyEvCommandNow(pendingEvIndex[0], persist = false)
                evCommandJob = null
            }
        }
    }
    fun commitEvCommand() {
        evCommandJob?.cancel()
        evCommandJob = null
        applyEvCommandNow(pendingEvIndex[0], persist = true)
    }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var videoCaptureUseCase by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var captureSetupReady by remember { mutableStateOf(false) }
    var deepCameraRebindToken by remember { mutableIntStateOf(0) }

    suspend fun captureDeepCamera2Burst(
        cameraId: String,
        requestedFrames: Int,
        requestedWindowMs: Long,
        rotationDegrees: Int
    ): Pair<Triple<File, BurstCaptureStats, BurstFeasibilityPlan>?, Boolean> {
        var cameraXReleased = false
        var cameraXRestored = true
        var result: Triple<File, BurstCaptureStats, BurstFeasibilityPlan>? = null
        var outputFile: File? = null
        try {
            // Fuse the latest CameraX YUV frames first. They are used only for the small
            // frozen processing preview; the final still always uses the full-resolution JPEG.
            val zslFrames = deepBurstEngine.zslBuffer().snapshotLatest(6)
            val zslPreview = if (zslFrames.size >= 2) {
                withContext(Dispatchers.IO) {
                    runCatching { deepBurstEngine.mergeFromZslBuffer(6) }
                        .onFailure { android.util.Log.w("FUJI_DEEP_ZSL", "Preview ZSL merge skipped", it) }
                        .getOrNull()
                }
            } else null
            if (zslPreview != null) {
                withContext(Dispatchers.Main.immediate) {
                    frozenPreviewBitmap = zslPreview.asImageBitmap()
                }
            }
            android.util.Log.i(
                "FUJI_DEEP_ZSL",
                "ringFrames=${zslFrames.size} previewMerged=${zslPreview != null} " +
                    "previewSize=${zslFrames.firstOrNull()?.width ?: 0}x${zslFrames.firstOrNull()?.height ?: 0}"
            )

            // Camera2 must exclusively own the camera. Release CameraX before opening the YUV session.
            val provider = withContext(Dispatchers.IO) {
                ProcessCameraProvider.getInstance(context).get()
            }
            withContext(Dispatchers.Main.immediate) {
                provider.unbindAll()
                camera = null
                imageCapture = null
                captureSetupReady = false
            }
            cameraXReleased = true
            delay(350L)

            deepBurstEngine.updateExposureMetadata(deepBurstIso.get(), deepBurstExposureNs.get())
            val plan = withContext(Dispatchers.IO) {
                deepBurstEngine.planBurst(
                    cameraId = cameraId,
                    requestedFrames = requestedFrames,
                    requestedWindowMs = requestedWindowMs,
                    preferHighFpsOverMaxRes = true
                )
            }
            android.util.Log.i(
                "FUJI_DEEP_BURST",
                "PLAN cameraId=$cameraId frames=$requestedFrames windowMs=$requestedWindowMs " +
                    "yuv=${plan.chosenYuvSize.width}x${plan.chosenYuvSize.height} " +
                    "sensorMaxFps=${"%.2f".format(Locale.US, plan.sensorMaxYuvFps)} " +
                    "estimatedMs=${plan.estimatedMinDurationMs} feasible=${plan.achievableInRequestedWindow} " +
                    "streaming=${plan.useStreamingMerge} readerImages=${plan.recommendedMaxImagesInReader} " +
                    "reason=${plan.reason}"
            )

            val opened = CompletableDeferred<Pair<Boolean, String>>()
            deepBurstEngine.openSession(
                cameraId = cameraId,
                previewSurface = null,
                burstSize = plan.chosenYuvSize,
                maxReaderImages = plan.recommendedMaxImagesInReader.coerceIn(4, 8)
            ) { success, message ->
                if (!opened.isCompleted) opened.complete(success to message)
            }
            val openResult = withTimeoutOrNull(8_000L) { opened.await() }
                ?: (false to "Camera2 open/session timeout")
            android.util.Log.i("FUJI_DEEP_BURST", "SESSION cameraId=$cameraId success=${openResult.first} message=${openResult.second}")
            check(openResult.first) { openResult.second }

            val capturePair = withContext(Dispatchers.IO) {
                val requestedFps = requestedFrames * 1_000f / requestedWindowMs.coerceAtLeast(100L)
                deepBurstEngine.captureAndMergeBurst(
                    targetFrames = requestedFrames,
                    timeoutMs = (requestedWindowMs + 5_000L).coerceAtLeast(6_000L),
                    preferredFps = minOf(plan.sensorMaxYuvFps, requestedFps).coerceAtLeast(1f)
                )
            }
            val mergedBitmap = capturePair.first ?: error("Camera2 YUV burst produced no merged bitmap")
            val stats = capturePair.second
            check(stats.capturedCount >= 2 && stats.mergedCount >= 2) {
                "Camera2 YUV burst only captured ${stats.capturedCount} usable frames"
            }

            outputFile = File(context.cacheDir, "fuji-deep-yuv-${System.nanoTime()}.jpg")
            withContext(Dispatchers.IO) {
                val safeRotation = ((rotationDegrees % 360) + 360) % 360
                val uprightBitmap = if (safeRotation == 0) {
                    mergedBitmap
                } else {
                    val matrix = android.graphics.Matrix().apply { postRotate(safeRotation.toFloat()) }
                    Bitmap.createBitmap(
                        mergedBitmap, 0, 0, mergedBitmap.width, mergedBitmap.height, matrix, true
                    )
                }
                try {
                    // JPEG_INTERMEDIATE_ALLOWLIST: merged Camera2 YUV JPEG is a temporary stack source; final image is published by NightShotProcessor/WatermarkFinalizer.
                    java.io.FileOutputStream(outputFile!!).use { output ->
                        // JPEG_INTERMEDIATE_ALLOWLIST: merged Camera2 YUV JPEG is a temporary stack input; the final image is published by NightShotProcessor/WatermarkFinalizer.
                        check(uprightBitmap.compress(Bitmap.CompressFormat.JPEG, 96, output)) {
                            "Could not encode the merged Camera2 YUV frame"
                        }
                        output.flush()
                        }
                } finally {
                    if (uprightBitmap !== mergedBitmap && !uprightBitmap.isRecycled) uprightBitmap.recycle()
                    if (!mergedBitmap.isRecycled) mergedBitmap.recycle()
                }
            }
            check(outputFile!!.exists() && outputFile!!.length() > 0L) {
                "Camera2 YUV merged JPEG is empty"
            }
            result = Triple(outputFile!!, stats, plan)
            android.util.Log.i(
                "FUJI_DEEP_BURST",
                "CAPTURED cameraId=$cameraId frames=${stats.capturedCount} merged=${stats.mergedCount} " +
                    "failed=${stats.failedFrameCount} fps=${"%.2f".format(Locale.US, stats.achievedFps)} " +
                    "captureMs=${stats.captureElapsedMs} mergeMs=${stats.mergeElapsedMs} " +
                    "ghostRatio=${"%.4f".format(Locale.US, stats.rejectedGhostPixelsRatio)} " +
                    "physicalId=${stats.activePhysicalId ?: "HAL-unreported"} timestamps=${stats.frameTimestampsNs.size}"
            )
        } catch (failure: Throwable) {
            if (failure is kotlinx.coroutines.CancellationException) throw failure
            android.util.Log.w(
                "FUJI_DEEP_BURST",
                "Camera2 exclusive burst unavailable; CameraX JPEG stack will be used. cameraId=$cameraId",
                failure
            )
            outputFile?.let { runCatching { it.delete() } }
            result = null
        } finally {
            runCatching { deepBurstEngine.closeSession() }
            if (cameraXReleased) {
                withContext(Dispatchers.Main.immediate) {
                    deepCameraRebindToken++
                }
                cameraXRestored = withTimeoutOrNull(15_000L) {
                    while (!captureSetupReady || camera == null || imageCapture == null) delay(100L)
                    true
                } ?: false
                if (!cameraXRestored) {
                    outputFile?.let { runCatching { it.delete() } }
                    result = null
                    android.util.Log.e("FUJI_DEEP_BURST", "CameraX could not rebind after Camera2 session")
                } else {
                    android.util.Log.i("FUJI_DEEP_BURST", "CameraX restored after exclusive Camera2 capture")
                }
            }
        }
        return result to cameraXRestored
    }

    LaunchedEffect(faceTrackingMode, camera, activeCameraDetails) {
        val active = camera
        if (faceTrackingMode == "off") {
            faceTrackCenterState.value = null
            faceTrackSizeState.value = null
            faceEyeCenterState.value = null
            hardwareFaceDetectionAvailable = false
            active?.let { bound ->
                runCatching {
                    Camera2CameraControl.from(bound.cameraControl).addCaptureRequestOptions(
                        CaptureRequestOptions.Builder()
                            .setCaptureRequestOption(
                                CaptureRequest.STATISTICS_FACE_DETECT_MODE,
                                CaptureRequest.STATISTICS_FACE_DETECT_MODE_OFF
                            )
                            .build()
                    )
                }
            }
            return@LaunchedEffect
        }
        if (active == null) return@LaunchedEffect

        // Camera2 Face returns eye centres only; it has no per-eye contour area.
        // FACE+EYE therefore uses ML Kit contours so the 25%-larger/500ms switch
        // rule works consistently on every device, including Camera2 FULL devices.
        if (faceTrackingMode == "face_eye") {
            hardwareFaceDetectionAvailable = false
            runCatching {
                Camera2CameraControl.from(active.cameraControl).addCaptureRequestOptions(
                    CaptureRequestOptions.Builder()
                        .setCaptureRequestOption(
                            CaptureRequest.STATISTICS_FACE_DETECT_MODE,
                            CaptureRequest.STATISTICS_FACE_DETECT_MODE_OFF
                        )
                        .build()
                )
            }.onFailure {
                android.util.Log.w("FUJI_FACE_TRACK", "Could not disable Camera2 face detection for contour-based FACE+EYE.", it)
            }
            android.util.Log.i(
                "FUJI_FACE_TRACK",
                "FACE+EYE uses ML Kit 640x480 contours for per-eye area hysteresis (Camera2 eye centres have no contour size)."
            )
            return@LaunchedEffect
        }

        val cameraId = activeCameraDetails?.id
            ?: CameraKit.cameraIdOf(active.cameraInfo)
        if (cameraId.isNullOrBlank()) return@LaunchedEffect
        val availableModes = runCatching {
            CameraEnumerator.requireCharacteristics(context, cameraId)
                .get(CameraCharacteristics.STATISTICS_INFO_AVAILABLE_FACE_DETECT_MODES)
                ?: intArrayOf()
        }.getOrDefault(intArrayOf())
        val selectedMode = when {
            availableModes.contains(CaptureRequest.STATISTICS_FACE_DETECT_MODE_FULL) ->
                CaptureRequest.STATISTICS_FACE_DETECT_MODE_FULL
            availableModes.contains(CaptureRequest.STATISTICS_FACE_DETECT_MODE_SIMPLE) ->
                CaptureRequest.STATISTICS_FACE_DETECT_MODE_SIMPLE
            else -> null
        }
        hardwareFaceDetectionAvailable = selectedMode != null
        if (selectedMode == null) {
            android.util.Log.i("FUJI_FACE_TRACK", "No Camera2 FULL/SIMPLE face mode; selecting ML Kit fallback.")
            return@LaunchedEffect
        }
        runCatching {
            Camera2CameraControl.from(active.cameraControl).addCaptureRequestOptions(
                CaptureRequestOptions.Builder()
                    .setCaptureRequestOption(CaptureRequest.STATISTICS_FACE_DETECT_MODE, selectedMode)
                    .build()
            )
        }.onFailure {
            hardwareFaceDetectionAvailable = false
            android.util.Log.w("FUJI_FACE_TRACK", "Could not enable Camera2 face detection; selecting ML Kit fallback.", it)
        }
    }

    // 3.1.0 is locked to landscape; the old portrait/landscape transition is removed.

    var previewUseCase by remember { mutableStateOf<Preview?>(null) }
    var analysisUseCase by remember { mutableStateOf<ImageAnalysis?>(null) }
    var analysisFrameAnalyzer by remember { mutableStateOf<ImageAnalysis.Analyzer?>(null)}
    val imageQuality = appPrefs.getString("image_quality", "Best") ?: "Best"
    var rawCaptureMode by remember {
        mutableStateOf(
            when (appPrefs.getString("raw_capture_mode", "jpeg") ?: "jpeg") {
                "raw_plus", "raw_dream", "raw" -> "raw"
                else -> "jpeg"
            }
        )
    }
    var uhdCaptureEnabled by remember { mutableStateOf(false) }
    var fhdCaptureEnabled by remember { mutableStateOf(false) }
    var uhdPlusCaptureEnabled by remember { mutableStateOf(false) }
    var hdrEnabled by remember {
        mutableStateOf(appPrefs.getBoolean("hdr_enabled", appPrefs.getBoolean("hdr_coming_soon", false)))
    }
    var preserveUltraHdrOutput by remember { mutableStateOf(false) }
    var softwareHdrFallback by remember { mutableStateOf(false) }
    var nightShotMode by remember {
        mutableStateOf(appPrefs.getString("nightshot_mode", "off") ?: "off")
    }
    var lunaNovaAiModelStatus by remember { mutableStateOf(LunaNovaAiRuntime.status()) }

    // Load the same ONNX model before capture whenever Nova 1 or Night Shot is selected.
    // CameraX remains live; model warm-up runs off the UI thread and never falls back to
    // an unprocessed JPEG if the selected model is unavailable.
    LaunchedEffect(lunaNovaMode, nightShotMode) {
        val aiRequired = lunaNovaMode == LunaNovaCapturePolicy.MODE_NOVA_1 ||
            nightShotMode == "night"
        if (!aiRequired) {
            lunaNovaAiModelStatus = LunaNovaAiRuntime.status()
            return@LaunchedEffect
        }
        lunaNovaAiModelStatus = "LOADING · lunanova.onnx"
        val loaded = runCatching {
            withContext(Dispatchers.IO) { LunaNovaAiRuntime.warmUp(context) }
        }
        lunaNovaAiModelStatus = loaded.fold(
            onSuccess = { backend -> "READY · $backend" },
            onFailure = { failure ->
                "ERROR · " + (failure.message ?: failure.javaClass.simpleName).take(90)
            }
        )
    }

    LaunchedEffect(xHalfModeEnabled, lunaNovaMode, nightShotMode) {
        if (!xHalfModeEnabled) return@LaunchedEffect
        nightShotTonePadVisible = false
        val editor = appPrefs.edit()
        if (lunaNovaMode != LunaNovaCapturePolicy.MODE_OFF && !XHalfModePolicy.allowsNovaOne()) {
            lunaNovaMode = LunaNovaCapturePolicy.MODE_OFF
            editor.putString("lunanova_mode", LunaNovaCapturePolicy.MODE_OFF)
        }
        if (nightShotMode != "off" && !XHalfModePolicy.allowsNightShot()) {
            nightShotMode = "off"
            editor.putString("nightshot_mode", "off")
        }
        editor.apply()
    }

    LaunchedEffect(xHalfModeEnabled, activeFilter, xHalfFilterPresets) {
        if (xHalfModeEnabled && xHalfFilterPresets.none { it.first == activeFilter }) {
            activeFilter = "None"
            appPrefs.edit().putString("selected_filter", "None").apply()
        }
    }

    LaunchedEffect(nightShotMode, mode) {
        if (nightShotMode != "night" || mode != "Pro") {
            nightShotTonePadVisible = false
        }
    }

    fun restorePersistedEvToCamera(active: Camera) {
        if (mode != "Pro" || nightShotMode != "off" || manualExposure) return
        val range = active.cameraInfo.exposureState.exposureCompensationRange
        val stored = appPrefs.getInt("pro_ev_index", evIndex).coerceIn(range.lower, range.upper)
        evIndex = stored
        evDragPositionState.floatValue = stored.toFloat()
        pendingEvIndex[0] = stored
        runCatching { active.cameraControl.setExposureCompensationIndex(stored) }
            .onSuccess {
                CrashContextDiagnostics.recordUiEvent("EV_RESTORED index=$stored cameraBindGeneration=$cameraBindGeneration")
                android.util.Log.i("FUJI_EV", "Restored persisted EV index=$stored on camera bind/resume")
            }
            .onFailure { android.util.Log.w("FUJI_EV", "Could not restore persisted EV index=$stored", it) }
    }

    LaunchedEffect(camera, cameraBindGeneration, mode, nightShotMode, manualExposure) {
        camera?.let(::restorePersistedEvToCamera)
    }

    DisposableEffect(lifecycleOwner, camera, mode, nightShotMode, manualExposure) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                camera?.let(::restorePersistedEvToCamera)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var nightShotFrameCount by remember {
        mutableIntStateOf(appPrefs.getInt("nightshot_frame_count", 6).coerceIn(4, 12))
    }
    var nightShotCapturedFrameCount by remember { mutableIntStateOf(0) }
    var nightShotTargetFrameCount by remember { mutableIntStateOf(30) }
    var nightShotDurationSeconds by remember {
        mutableIntStateOf(appPrefs.getInt("nightshot_duration_seconds", 5).let { if (it in listOf(5, 10, 3)) it else 5 })
    }
    var starTrailExposureSeconds by remember {
        mutableIntStateOf(appPrefs.getInt("star_trails_exposure_seconds", 4).coerceIn(1, 8))
    }
    var nightExtensionActive by remember { mutableStateOf(false) }
    var nightShotCaptureInProgress by remember { mutableStateOf(false) }
    var starTrailCaptureInProgress by remember { mutableStateOf(false) }
    var starTrailStopRequested by remember { mutableStateOf(false) }
    var starTrailFrameCount by remember { mutableIntStateOf(0) }
    var starTrailStartedAtMillis by remember { mutableLongStateOf(0L) }
    var starTrailElapsedSeconds by remember { mutableIntStateOf(0) }
    var starTrailTimerJob by remember { mutableStateOf<Job?>(null) }
    var starTrailExposureStatus by remember { mutableStateOf("Đang kiểm tra hỗ trợ phơi sáng") }
    var lowLightDetected by remember { mutableStateOf(false) }
    var lowLightCandidateStartedAtMs by remember { mutableLongStateOf(0L) }
    val lowLightMeanLumaState = remember { mutableFloatStateOf(1f) }
    var lowLightIsoActive by remember { mutableStateOf(false) }
    val lowLightDetectedState = rememberUpdatedState(lowLightDetected)

    LaunchedEffect(
        isProcessing,
        nightShotCaptureInProgress,
        starTrailCaptureInProgress,
        bracketCaptureActive
    ) {
        val captureBusy = isProcessing ||
            nightShotCaptureInProgress || starTrailCaptureInProgress || bracketCaptureActive
        if (captureBusy) {
            CaptureDiagnostics.resetPeakMemory()
            while (true) {
                CaptureDiagnostics.samplePeakMemory()
                delay(100L)
            }
        }
    }
    val lowLightIsoState = rememberUpdatedState(lowLightIsoActive)

    var lowLightGyroMoving by remember { mutableStateOf(false) }
    val lowLightGyroMovingState = rememberUpdatedState(lowLightGyroMoving)
    DisposableEffect(sensorManager, lowLightDetected, lowLightIsoActive) {
        val gyroSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        if (sensorManager == null || gyroSensor == null || !(lowLightDetected || lowLightIsoActive)) {
            lowLightGyroMoving = false
            onDispose { }
        } else {
            val listener = object : SensorEventListener {
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

                override fun onSensorChanged(event: SensorEvent?) {
                    val sample = event ?: return
                    val moving = lowLightAfGyroMotionDetected(
                        sample.values.getOrElse(0) { Float.NaN },
                        sample.values.getOrElse(1) { Float.NaN },
                        sample.values.getOrElse(2) { Float.NaN }
                    )
                    if (moving != lowLightGyroMovingState.value) lowLightGyroMoving = moving
                }
            }
            sensorManager.registerListener(listener, gyroSensor, SensorManager.SENSOR_DELAY_GAME)
            onDispose { sensorManager.unregisterListener(listener) }
        }
    }
    var milkyWayStackEnabled by remember {
        mutableStateOf(appPrefs.getBoolean("milky_way_stack_enabled", false))
    }
    var showLunaNova by remember { mutableStateOf(false) }
    var modeActivationMessage by remember { mutableStateOf<String?>(null) }
    val modeActivationAlpha = remember { Animatable(0f) }
    LaunchedEffect(modeActivationMessage) {
        modeActivationMessage ?: return@LaunchedEffect
        modeActivationAlpha.snapTo(0f)
        modeActivationAlpha.animateTo(1f, tween(180, easing = FastOutSlowInEasing))
        delay(1_050L)
        modeActivationAlpha.animateTo(0f, tween(220, easing = FastOutSlowInEasing))
        modeActivationMessage = null
    }
    LaunchedEffect(mode, ratioIdx, showQuick, filterDialogVisible, showLunaNova) {
        val activePanel = when {
            showQuick -> "Q_MENU"
            filterDialogVisible -> "FILM_FILTERS"
            showLunaNova -> "LUNANOVA"
            else -> "NONE"
        }
        CrashContextDiagnostics.updateCameraState(
            mode = mode,
            panel = activePanel,
            aspectRatio = "ratio_index=$ratioIdx",
            orientation = if (configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) "LANDSCAPE" else "PORTRAIT",
            language = AppLanguageManager.currentLanguage,
            uiStyle = if (appPrefs.getBoolean("simple_ui_mode_enabled", false)) "SIMPLE" else "LCD"
        )
    }
    LaunchedEffect(
        mode, front, illuminationMode, timerSec, ultraHdr, renderEngine, metering,
        nightShotMode, nightShotFrameCount, nightShotDurationSeconds, starTrailExposureSeconds, rawCaptureMode,
        manualExposure, manualIsoEnabled, manualShutterEnabled, manualColorTempEnabled,
        manualColorTemp, manualIso, manualShutterNs, manualFocus, proSel, evIndex,
        milkyWayStackEnabled
    ) {
        appPrefs.edit()
            .putString("camera_mode", mode)
            .putBoolean("camera_front_facing", front)
            .putInt("camera_flash_mode", if (illuminationMode == "continuous") ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF)
            .putString("camera_illumination_mode", illuminationMode)
            .putInt("camera_timer_seconds", timerSec)
            .putBoolean("ultra_hdr_enabled", ultraHdr)
            .putString("camera_render_engine", renderEngine)
            .putInt("camera_metering_index", metering)
            .putString("nightshot_mode", nightShotMode)
            .putInt("nightshot_frame_count", nightShotFrameCount)
            .putInt("nightshot_duration_seconds", nightShotDurationSeconds)
            .putInt("star_trails_exposure_seconds", starTrailExposureSeconds)
            .putBoolean("pro_manual_exposure_enabled", manualExposure)
            .putBoolean("pro_manual_iso_enabled", manualIsoEnabled)
            .putBoolean("pro_manual_shutter_enabled", manualShutterEnabled)
            .putBoolean("pro_manual_wb_enabled", manualColorTempEnabled)
            .putInt("pro_manual_wb_kelvin", manualColorTemp)
            .putInt("pro_manual_iso", manualIso)
            .putLong("pro_manual_shutter_ns", manualShutterNs)
            .putFloat("pro_manual_focus", manualFocus)
            .putBoolean("milky_way_stack_enabled", milkyWayStackEnabled)
            .putString("pro_selected_control", proSel)
            .putInt("pro_ev_index", evIndex)
            .apply()
    }
    // NightShot must use normal auto exposure: lock EV at zero and do not expose
    // the regular EV slider while either NightShot capture mode is selected.
    LaunchedEffect(nightShotMode, mode, camera) {
        if (mode == "Pro" && nightShotMode != "off") {
            evIndex = 0
            camera?.let { active ->
                runCatching {
                    // Reset only AE state. A global clear also removed CONTROL_ZOOM_RATIO,
                    // AF, AWB, face-detection and other user controls during NightShot entry.
                    applyAutoExposure(active)
                    applyCameraAeLock(active, false)
                    active.cameraControl.setExposureCompensationIndex(0)
                }
            }
        }
    }
    LaunchedEffect(zoomSel, xHalfModeEnabled) {
        val persistedZoom = if (xHalfModeEnabled) XHalfModePolicy.lockedZoomRatio() else zoomSel
        if (xHalfModeEnabled && zoomSel != persistedZoom) zoomSel = persistedZoom
        delay(250)
        appPrefs.edit().putFloat("camera_zoom_ratio", persistedZoom).apply()
    }

    LaunchedEffect(camera, cameraBindGeneration, zoomRestoreBindGeneration, zoomRestorePending, xHalfModeEnabled) {
        if (xHalfModeEnabled) {
            zoomRestorePending = false
            return@LaunchedEffect
        }
        val active = camera ?: return@LaunchedEffect
        if (!zoomRestorePending || zoomRestoreBindGeneration != cameraBindGeneration) return@LaunchedEffect
        val expected = zoomRestoreExpectedCameraRatio
        val userGeneration = zoomRestoreInteractionGeneration
        val startedAt = SystemClock.elapsedRealtime()
        var acknowledged = false
        while (SystemClock.elapsedRealtime() - startedAt < 500L) {
            if (camera !== active || zoomInteractionGeneration[0] != userGeneration) break
            val observed = zoomFromCaptureResult
            if (isZoomWithinRestoreTolerance(observed, expected)) {
                acknowledged = true
                break
            }
            delay(16L)
        }
        if (camera === active && zoomRestoreBindGeneration == cameraBindGeneration) {
            val observed = zoomFromCaptureResult
            if (zoomInteractionGeneration[0] == userGeneration) {
                if (acknowledged) {
                    android.util.Log.i(
                        "FUJI_ZOOM_RESTORE",
                        "ACK cameraId=${activeCameraDetails?.id ?: "unknown"} expected=$expected actual=$observed elapsedMs=${SystemClock.elapsedRealtime() - startedAt}"
                    )
                } else if (observed.isFinite()) {
                    android.util.Log.w(
                        "FUJI_ZOOM_RESTORE",
                        "TIMEOUT cameraId=${activeCameraDetails?.id ?: "unknown"} expected=$expected actual=$observed elapsedMs=${SystemClock.elapsedRealtime() - startedAt}"
                    )
                    if (digitalZoomCropScale <= 1.001f && kotlin.math.abs(observed - zoomSel) > 0.05f) {
                        zoomSel = observed
                        actualZoomRatio = observed
                        appPrefs.edit().putFloat("camera_zoom_ratio", observed).apply()
                        android.util.Log.w("FUJI_ZOOM_SYNC", "RESTORE_TIMEOUT_SYNC actual=$observed")
                    }
                } else {
                    android.util.Log.w(
                        "FUJI_ZOOM_RESTORE",
                        "TIMEOUT_NO_CAPTURE_RESULT cameraId=${activeCameraDetails?.id ?: "unknown"} expected=$expected"
                    )
                }
            } else {
                android.util.Log.d("FUJI_ZOOM_RESTORE", "SKIP userInteractionChanged generation=${zoomInteractionGeneration[0]}")
            }
            zoomRestorePending = false
        }
    }

    LaunchedEffect(zoomFromCaptureResult, zoomSel, zoomBarDrawRatio.floatValue, cameraBindGeneration, xHalfModeEnabled) {
        if (xHalfModeEnabled) {
            val lockedZoom = XHalfModePolicy.lockedZoomRatio()
            digitalZoomCropScale = lockedZoom
            actualZoomRatio = lockedZoom
            zoomBarDrawRatio.floatValue = lockedZoom
            return@LaunchedEffect
        }
        val observed = zoomFromCaptureResult
        if (!observed.isFinite() || camera == null || zoomRestorePending) return@LaunchedEffect

        // Camera2 CONTROL_ZOOM_RATIO may be advertised more accurately than CameraX's
        // ZoomState on OEM logical cameras. Compare the requested total ratio with the
        // actual CaptureResult ratio; any unfulfilled segment becomes a real preview
        // and saved-JPEG crop instead of a zoom slider that moves without changing image.
        val requestedTotal = zoomBarDrawRatio.floatValue
            .takeIf { it.isFinite() && it > 0f } ?: zoomSel
        val observedSafe = observed.coerceAtLeast(0.01f)
        val liveAssessment = Camera2Info.opticalZoomAssessment(
            activeCameraDetails,
            activePhysicalCameraDetails,
            camera2Inventory
        )
        val activeLensBase = cameraLensBaseZoomRatio(
            activeEquivalent35Mm = activeCameraDetails?.eq35Mm ?: activeCameraDetails?.eq35MmMaximum,
            mainEquivalent35Mm = liveAssessment.mainEquivalent35Mm,
            activeCameraIsLogical = activeCameraDetails?.isLogicalMulti == true,
            activeCameraFacing = activeCameraDetails?.facing,
            activeCameraParentId = activeCameraDetails?.parentId
        )
        val observedTotal = observedSafe * activeLensBase
        val requiredCrop = (requestedTotal / observedTotal.coerceAtLeast(0.01f)).coerceAtLeast(1f)
        if (kotlin.math.abs(digitalZoomCropScale - requiredCrop) > 0.001f) {
            digitalZoomCropScale = requiredCrop
        }
        actualZoomRatio = observedTotal

        if (zoomHoldDirection[0] != 0 || zoomAnimationJob?.isActive == true) {
            return@LaunchedEffect
        }
        if (requiredCrop > 1.001f) {
            android.util.Log.i(
                "FUJI_ZOOM_CONTROL",
                "DIGITAL_FALLBACK requested=$requestedTotal cameraResult=$observedSafe crop=$requiredCrop"
            )
            return@LaunchedEffect
        }
        val drift = kotlin.math.abs(observedTotal - zoomSel)
        if (drift > 0.05f && requiredCrop <= 1.001f) {
            val previous = zoomSel
            zoomSel = observedTotal
            zoomBarDrawRatio.floatValue = observedTotal
            appPrefs.edit().putFloat("camera_zoom_ratio", observedTotal).apply()
            android.util.Log.w(
                "FUJI_ZOOM_SYNC",
                "CAPTURE_RESULT_DRIFT previous=$previous observedTotal=$observedTotal delta=$drift cameraBindGeneration=$cameraBindGeneration"
            )
        }
    }

    DisposableEffect(Unit) {
        onDispose { CameraSoundEngine.stopAll() }
    }
    // Zoom hold input is driven only by zoomBarRequests (conflated, 30Hz hardware cap).
    // The former frame-clock loop raced this queue and caused visible lens jitter.
    LaunchedEffect(evHoldDirection, camera, mode, proSel) {
        val direction = evHoldDirection
        val active = camera
        val range = active?.cameraInfo?.exposureState?.exposureCompensationRange
        if (direction == 0 || active == null || range == null) return@LaunchedEffect
        delay(FUJI_KEY_HOLD_THRESHOLD_MS)
        if (evHoldDirection != direction) return@LaunchedEffect
        var lastEvFuture: com.google.common.util.concurrent.ListenableFuture<*>? = null
        var targetIndex = evIndex.coerceIn(range.lower, range.upper)
        // A hold crossing the key threshold gets one immediate EV step; a short tap
        // is handled only by FujiKey.onClick and never enters this repeating loop.
        val firstHeldIndex = (targetIndex + direction).coerceIn(range.lower, range.upper)
        if (firstHeldIndex != targetIndex) {
            targetIndex = firstHeldIndex
            evIndex = targetIndex
            manualExposure = false
            lastEvFuture = active.cameraControl.setExposureCompensationIndex(targetIndex)
        }
        var previousFrame = 0L
        var heldSeconds = 0f
        var accumulator = 0f
        var lastDiagnosticAt = SystemClock.uptimeMillis()
        var tickCount = 0
        android.util.Log.d("FUJI_EV", "PRESS_START direction=$direction index=$targetIndex")
        while (true) {
            val frame = withFrameNanos { it }
            val dt = if (previousFrame == 0L) 0f else
                ((frame - previousFrame) / 1_000_000_000f).coerceIn(0f, 0.05f)
            previousFrame = frame
            if (dt <= 0f) continue
            heldSeconds += dt
            accumulator += dt
            val interval = (0.24f - heldSeconds * 0.055f).coerceAtLeast(0.08f)
            if (accumulator >= interval) {
                accumulator -= interval
                val next = (targetIndex + direction).coerceIn(range.lower, range.upper)
                if (next == targetIndex) break
                targetIndex = next
                evIndex = next
                manualExposure = false
                lastEvFuture = active.cameraControl.setExposureCompensationIndex(next)
                tickCount++
            }
            val now = SystemClock.uptimeMillis()
            if (now - lastDiagnosticAt >= 1_000L) {
                val commandState = when {
                    lastEvFuture == null -> "NO_COMMAND"
                    !lastEvFuture!!.isDone -> "PENDING"
                    else -> runCatching {
                        lastEvFuture!!.get()
                        "COMPLETED"
                    }.getOrElse { "FAILED:${it.cause?.javaClass?.simpleName ?: it.javaClass.simpleName}" }
                }
                android.util.Log.d(
                    "FUJI_EV",
                    "HOLD_TICK direction=$direction ticks=$tickCount index=$targetIndex cameraIndex=${active.cameraInfo.exposureState.exposureCompensationIndex} command=$commandState"
                )
                lastDiagnosticAt = now
                tickCount = 0
            }
        }
    }

    val shutterButtonImageUri = appPrefs.getString("shutter_button_image_uri", null)
    LaunchedEffect(shutterButtonImageUri) {
        shutterButtonBitmap = if (shutterButtonImageUri.isNullOrBlank()) null else withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.loadThumbnail(Uri.parse(shutterButtonImageUri), Size(180, 180), null).asImageBitmap()
            }.getOrNull()
        }
    }

    // Fill the selected viewfinder ratio without stretching or changing the camera zoom.
    // PreviewView crops only the displayed preview bounds when the selected ratio differs
    // from the sensor stream, so 16:9, 1:1 and 21:9 do not remain visibly 4:3.
    val previewView = remember(context) {
        PreviewView(context).apply {
            // The 3.2.0 reference viewfinder is a full-bleed LCD window. FIT_CENTER
            // letterboxed the live image and made the overlay/HUD geometry visibly drift.
            scaleType = PreviewView.ScaleType.FILL_CENTER
            setBackgroundColor(android.graphics.Color.BLACK)
            // COMPATIBLE uses a TextureView-backed preview so PreviewView.bitmap can
            // preserve the exact last displayed frame during computational capture.
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    LaunchedEffect(cameraScreenVisible, isProcessing, previewUseCase, analysisUseCase, analysisFrameAnalyzer, previewView) {
        val activePreview = previewUseCase
        if (cameraScreenVisible) {
            runCatching { activePreview?.setSurfaceProvider(previewView.surfaceProvider) }
                .onFailure { android.util.Log.w("FUJI_CAMERA_VISIBILITY", "Could not resume preview surface", it) }
        } else {
            // Keep the camera bound for a quick return, but remove the hidden preview surface.
            runCatching { activePreview?.setSurfaceProvider(null) }
                .onFailure { android.util.Log.w("FUJI_CAMERA_VISIBILITY", "Could not pause preview surface", it) }
        }

        val shouldRunAnalysis = cameraScreenVisible && !isProcessing
        if (shouldRunAnalysis) {
            val analyzer = analysisFrameAnalyzer
            if (analyzer != null) {
                runCatching { analysisUseCase?.setAnalyzer(analysisExecutor, analyzer) }
                    .onFailure { android.util.Log.w("FUJI_CAMERA_VISIBILITY", "Could not resume image analysis", it) }
            }
        } else {
            // Still capture/preview remains bound. Pause secondary YUV analysis while
            // Settings cover the camera or LunaNova/Night Shot is consuming CPU.
            runCatching { analysisUseCase?.clearAnalyzer() }
                .onFailure { android.util.Log.w("FUJI_CAMERA_VISIBILITY", "Could not pause image analysis", it) }
        }
        CrashContextDiagnostics.recordUiEvent(
            "CAMERA_VISIBILITY visible=" + cameraScreenVisible +
                " processing=" + isProcessing +
                " previewSurface=" + (cameraScreenVisible && activePreview != null) +
                " analysisAttached=" + (shouldRunAnalysis && analysisFrameAnalyzer != null && analysisUseCase != null)
        )
    }
    val digitalZoomPreviewEffect = remember(previewView) { DigitalZoomPreviewEffect() }
    DisposableEffect(previewView, digitalZoomPreviewEffect) {
        onDispose {
            digitalZoomPreviewEffect.clear(previewView)
            CameraLutPreviewEffect.clear(previewView)
        }
    }
    LaunchedEffect(previewView, digitalZoomPreviewEffect) {
        previewView.clipToOutline = true
        previewView.outlineProvider = android.view.ViewOutlineProvider.BACKGROUND
        val initialScale = digitalZoomCropScaleState.value
            .takeIf { it.isFinite() && it >= 1f } ?: 1f
        val renderMethod = digitalZoomPreviewEffect.apply(previewView, initialScale)
        val matrixValues = FloatArray(9)
        previewView.matrix.getValues(matrixValues)
        previewTransformText = String.format(
            Locale.US,
            "render=%s view=%dx%d scale=(%.4f,%.4f) translation=(%.2f,%.2f) matrix=[%.4f,%.4f,%.4f;%.4f,%.4f,%.4f;%.4f,%.4f,%.4f] digitalCrop=%.4f",
            renderMethod,
            previewView.width,
            previewView.height,
            previewView.scaleX,
            previewView.scaleY,
            previewView.translationX,
            previewView.translationY,
            matrixValues[0], matrixValues[1], matrixValues[2],
            matrixValues[3], matrixValues[4], matrixValues[5],
            matrixValues[6], matrixValues[7], matrixValues[8],
            initialScale
        )
        android.util.Log.d("FUJI_ZOOM_PREVIEW_TRANSFORM", previewTransformText)
        snapshotFlow { digitalZoomCropScaleState.value }
            .distinctUntilChanged()
            .collect { nextScale ->
                val safeScale = nextScale.takeIf { it.isFinite() && it >= 1f } ?: 1f
                digitalZoomPreviewEffect.updateCropScale(previewView, safeScale)
            }
    }
    LaunchedEffect(previewView, activeFilter, nightShotMode, mode, lunaNovaMode, customLutCatalogRevision) {
        val prepared = withContext(Dispatchers.IO) {
            runCatching { CameraLutPreviewEffect.prepare(context, activeFilter) }
                .onFailure {
                    android.util.Log.e("FUJI_LIVE_LUT", "Could not prepare live filter $activeFilter", it)
                }
                .getOrNull()
        }
        val method = CameraLutPreviewEffect.install(
            context, previewView, activeFilter, prepared,
            digitalZoomPreviewEffect.currentRenderEffect()
        )
        CrashContextDiagnostics.recordUiEvent(
            "LIVE_LUT_EFFECT preset=$activeFilter method=$method api=${android.os.Build.VERSION.SDK_INT}"
        )
    }
    var previewStreamState by remember(previewView) {
        mutableStateOf(
            previewView.previewStreamState.value ?: PreviewView.StreamState.IDLE
        )
    }
    // CameraX may report STREAMING before a newly rebound TextureView has drawn a
    // usable frame. Keep the last verified LCD frame until the actual surface bitmap
    // is readable again; STREAMING alone is not proof that the viewfinder is visible.
    var previewLiveFrameValidated by remember(previewView) { mutableStateOf(false) }
    var previewValidatedBindGeneration by remember(previewView) { mutableIntStateOf(-1) }
    var previewGapStartedAtMs by remember(previewView) { mutableLongStateOf(0L) }
    val frozenPreviewAlpha = animateFloatAsState(
        targetValue = if (
            shouldDisplayFrozenPreview(
                snapshotAvailable = frozenPreviewBitmap != null,
                previewStreamIsStreaming = previewStreamState == PreviewView.StreamState.STREAMING && previewLiveFrameValidated,
                isProcessing = isProcessing,
                previewFreezeEffect = previewFreezeEffect,
                stillCaptureInFlight = captureSubmissionInFlight
            )
        ) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (captureSubmissionInFlight) 55 else 150,
            easing = FastOutSlowInEasing
        ),
        label = "frozen preview crossfade"
    )
    val previewBindGenerationState = rememberUpdatedState(cameraBindGeneration)
    LaunchedEffect(
        previewStreamState,
        previewFreezeEffect,
        isProcessing,
        captureSubmissionInFlight,
        cameraBindGeneration
    ) {
        // A camera/lens rebind can keep CameraX's STREAMING state unchanged while the
        // SurfaceTexture is replaced. Invalidate the old readiness result by generation.
        if (previewValidatedBindGeneration != cameraBindGeneration) {
            previewValidatedBindGeneration = cameraBindGeneration
            previewLiveFrameValidated = false
        }
        if (previewStreamState != PreviewView.StreamState.STREAMING) {
            previewLiveFrameValidated = false
            return@LaunchedEffect
        }
        if (captureSubmissionInFlight) {
            previewLiveFrameValidated = false
            return@LaunchedEffect
        }
        if (previewFreezeEffect != "off" || isProcessing) return@LaunchedEffect

        // Require two readable frames from PreviewView before removing the retained
        // image. This covers both the HAL pause during a still capture and the
        // SurfaceTexture restart after switching an independent optical camera.
        var validFrames = 0
        repeat(12) {
            if (previewStreamState != PreviewView.StreamState.STREAMING ||
                captureSubmissionInFlight ||
                previewFreezeEffect != "off" ||
                isProcessing
            ) return@LaunchedEffect
            val bitmap = runCatching { previewView.bitmap }.getOrNull()
            val valid = bitmap?.let { frame ->
                runCatching {
                    if (frame.isRecycled || frame.width <= 0 || frame.height <= 0) {
                        false
                    } else {
                        val xs = intArrayOf(
                            frame.width / 4,
                            frame.width / 2,
                            (frame.width * 3) / 4
                        ).map { it.coerceIn(0, frame.width - 1) }
                        val ys = intArrayOf(
                            frame.height / 4,
                            frame.height / 2,
                            (frame.height * 3) / 4
                        ).map { it.coerceIn(0, frame.height - 1) }
                        isUsablePreviewSnapshot(IntArray(9) { index ->
                            frame.getPixel(xs[index % 3], ys[index / 3])
                        })
                    }
                }.getOrDefault(false)
            } ?: false
            validFrames = if (valid) validFrames + 1 else 0
            if (validFrames >= 2) {
                // Promote only a frame that passed two consecutive readable-preview
                // samples. Keep it as the last-known-good LCD image for the next still
                // capture or optical lens rebind. At shutter time PreviewView.bitmap may
                // already be black because the HAL has paused its SurfaceTexture.
                val retainedFrame = bitmap?.let { frame ->
                    runCatching {
                        if (!frame.isRecycled && frame.width > 0 && frame.height > 0) {
                            Bitmap.createBitmap(frame).asImageBitmap()
                        } else null
                    }.onFailure {
                        android.util.Log.w(
                            "FUJI_PREVIEW_GAP",
                            "Could not retain the last validated preview frame.",
                            it
                        )
                    }.getOrNull()
                }
                bitmap?.takeIf { !it.isRecycled }?.recycle()
                if (retainedFrame != null) {
                    lastGoodPreviewBitmap = retainedFrame
                    frozenPreviewBitmap = retainedFrame
                }
                previewLiveFrameValidated = true
                return@LaunchedEffect
            }
            bitmap?.takeIf { !it.isRecycled }?.recycle()
            delay(48L)
        }
        // On a genuinely dark scene, do not discard the last verified frame just
        // because a few sampled frames fall below the black-frame threshold.
        previewLiveFrameValidated = false
    }
    DisposableEffect(previewView, lifecycleOwner) {
        val observer = Observer<PreviewView.StreamState> { state ->
            val nextState = state ?: PreviewView.StreamState.IDLE
            val previousState = previewStreamState
            val nowMs = SystemClock.elapsedRealtime()
            if (nextState != PreviewView.StreamState.STREAMING) {
                previewLiveFrameValidated = false
            }
            if (previousState == PreviewView.StreamState.STREAMING &&
                nextState != PreviewView.StreamState.STREAMING
            ) {
                previewGapStartedAtMs = nowMs
                android.util.Log.w(
                    "FUJI_PREVIEW_GAP",
                    "START from=$previousState to=$nextState bindGeneration=${previewBindGenerationState.value} " +
                        "cameraId=${activeCameraDetails?.id ?: "unknown"} captureSubmit=$captureSubmissionInFlight " +
                        "capturePipeline=$capturePipelineInFlight processing=$isProcessing zoom=$zoomSel " +
                        "preferredLens=${zoomPreferredCameraId ?: "default"}"
                )
            } else if (previousState != PreviewView.StreamState.STREAMING &&
                nextState == PreviewView.StreamState.STREAMING
            ) {
                val gapMs = if (previewGapStartedAtMs > 0L) nowMs - previewGapStartedAtMs else -1L
                android.util.Log.i(
                    "FUJI_PREVIEW_GAP",
                    "END durationMs=$gapMs previous=$previousState bindGeneration=${previewBindGenerationState.value} cameraId=${activeCameraDetails?.id ?: "unknown"}"
                )
                previewGapStartedAtMs = 0L
            }
            previewStreamState = nextState
        }
        previewView.previewStreamState.observe(lifecycleOwner, observer)
        onDispose {
            val nowMs = SystemClock.elapsedRealtime()
            if (previewGapStartedAtMs > 0L) {
                android.util.Log.w(
                    "FUJI_PREVIEW_GAP",
                    "DISPOSE while preview unavailable durationMs=${nowMs - previewGapStartedAtMs} bindGeneration=${previewBindGenerationState.value}"
                )
                previewGapStartedAtMs = 0L
            }
            previewView.previewStreamState.removeObserver(observer)
            previewStreamState = PreviewView.StreamState.IDLE
        }
    }
    LaunchedEffect(previewView, previewStreamState, hasCam, cameraBindGeneration) {
        if (hasCam && previewStreamState != PreviewView.StreamState.STREAMING) {
            delay(1_500L)
            if (previewView.previewStreamState.value != PreviewView.StreamState.STREAMING) {
                android.util.Log.w(
                    "FUJI_PREVIEW_GAP",
                    "WATCHDOG no STREAMING frame after 1500ms state=${previewView.previewStreamState.value} bindGeneration=$cameraBindGeneration cameraId=${activeCameraDetails?.id ?: "unknown"}"
                )
            }
        }
    }
    // Keep FIT_CENTER in both orientations so the preview never auto-crops or zooms.
    LaunchedEffect(previewView, nightShotCaptureInProgress, starTrailCaptureInProgress, bracketCaptureActive, isProcessing) {
        previewView.keepScreenOn =
            nightShotCaptureInProgress || starTrailCaptureInProgress || bracketCaptureActive || isProcessing
    }

    /**
     * Retain the last verified real preview frame for short HAL/CameraX stream gaps.
     * PreviewView.bitmap can briefly return an all-black TextureView during lens or still
     * transitions, so never replace a previously valid frame with an unusable snapshot.
     */
    fun retainUsablePreviewSnapshot(source: String): Boolean {
        if (previewStreamState != PreviewView.StreamState.STREAMING ||
            previewView.width <= 0 || previewView.height <= 0
        ) {
            // The HAL may already have stopped or detached PreviewView before the shutter
            // callback runs. Still pin the previously verified frame; returning here without
            // it would leave the viewfinder exposed to the same black SurfaceTexture gap.
            lastGoodPreviewBitmap?.let { frozenPreviewBitmap = it }
            val unavailableReason = if (previewStreamState != PreviewView.StreamState.STREAMING) {
                "stream=$previewStreamState"
            } else {
                "view=${previewView.width}x${previewView.height}"
            }
            android.util.Log.d(
                "FUJI_PREVIEW_GAP",
                "SNAPSHOT source=$source valid=false retainedPrevious=" +
                    "${frozenPreviewBitmap != null} reason=$unavailableReason " +
                    "bindGeneration=$cameraBindGeneration"
            )
            return false
        }

        val snapshot = runCatching { previewView.bitmap }.getOrNull()
        val usableSnapshot = snapshot?.let { bitmap ->
            runCatching {
                if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) {
                    false
                } else {
                    val x1 = (bitmap.width / 4).coerceIn(0, bitmap.width - 1)
                    val x2 = (bitmap.width / 2).coerceIn(0, bitmap.width - 1)
                    val x3 = ((bitmap.width * 3) / 4).coerceIn(0, bitmap.width - 1)
                    val y1 = (bitmap.height / 4).coerceIn(0, bitmap.height - 1)
                    val y2 = (bitmap.height / 2).coerceIn(0, bitmap.height - 1)
                    val y3 = ((bitmap.height * 3) / 4).coerceIn(0, bitmap.height - 1)
                    isUsablePreviewSnapshot(
                        intArrayOf(
                            bitmap.getPixel(x1, y1), bitmap.getPixel(x2, y1), bitmap.getPixel(x3, y1),
                            bitmap.getPixel(x1, y2), bitmap.getPixel(x2, y2), bitmap.getPixel(x3, y2),
                            bitmap.getPixel(x1, y3), bitmap.getPixel(x2, y3), bitmap.getPixel(x3, y3)
                        )
                    )
                }
            }.onFailure {
                android.util.Log.w(
                    "FUJI_PREVIEW_GAP",
                    "Could not validate preview snapshot source=$source.",
                    it
                )
            }.getOrDefault(false)
        } ?: false

        if (usableSnapshot && snapshot != null) {
            val retained = snapshot.asImageBitmap()
            lastGoodPreviewBitmap = retained
            frozenPreviewBitmap = retained
        } else {
            // If the SurfaceTexture already went black before the shutter callback could
            // take a fresh snapshot, fall back to the last two-frame-validated camera image.
            lastGoodPreviewBitmap?.let { frozenPreviewBitmap = it }
        }
        android.util.Log.d(
            "FUJI_PREVIEW_GAP",
            "SNAPSHOT source=$source valid=${usableSnapshot && snapshot != null} " +
                "retainedPrevious=${frozenPreviewBitmap != null} " +
                "snapshotSize=${snapshot?.width ?: 0}x${snapshot?.height ?: 0} " +
                "bindGeneration=$cameraBindGeneration"
        )
        return usableSnapshot
    }

    // Preview and JPEG share one CameraX ViewPort. A generation guard prevents delayed
    // ProcessCameraProvider callbacks from applying geometry from an earlier rotation.
    LaunchedEffect(
        hasCam, front, ratioIdx, ultraHdr, renderEngine,
        nativeImageProcessingEnabled, livePhotoEnabled, lunaNovaMode, rawCaptureMode,
        uhdCaptureEnabled, fhdCaptureEnabled, uhdPlusCaptureEnabled, hdrEnabled, nightShotMode,
        starTrailExposureSeconds, mode, burstMode, hdrBracketMode, focusBracketMode,
        zoomPreferredCameraId, deepCameraRebindToken, cameraViewportKey
    ) {
        if (!hasCam) return@LaunchedEffect
        // A configuration change can arrive while CameraX has an outstanding still request
        // or while its saved image is being finalized. Do not unbind that CameraGraph until
        // the callback and export have released it; otherwise CameraX can cancel the request.
        snapshotFlow {
            isCameraGraphBusy(
                captureSubmissionInFlight = captureSubmissionInFlight,
                capturePipelineInFlight = capturePipelineInFlight,
                burstMode = burstMode,
                processing = isProcessing,
                multiFrameHoldActive = multiFrameHoldActive,
                nightShotCaptureInProgress = nightShotCaptureInProgress,
                livePhotoCaptureInProgress = livePhotoCaptureInProgress,
                starTrailCaptureInProgress = starTrailCaptureInProgress,
                bracketCaptureActive = bracketCaptureActive,
                zoomInteractionInFlight = zoomBarInteractionActive || zoomAnimationActive
            )
        }.first { busy -> !busy }
        // Disable new shutter submissions before the expensive capability scan starts.
        // This closes the gap where a user could tap the shutter during discovery and then
        // have the freshly-started bind call unbind the graph while that capture was queued.
        captureSetupReady = false
        if (!isProcessing && previewFreezeEffect == "off" &&
            previewStreamState == PreviewView.StreamState.STREAMING
        ) {
            // Preserve one real frame before unbinding the active Preview surface.
            retainUsablePreviewSnapshot("camera-rebind")
        }
        val discoveredCamera2 = if (camera2Inventory.isNotEmpty()) {
            camera2Inventory
        } else {
            withContext(Dispatchers.IO) {
                runCatching { Camera2Info.listCameras(context) }.getOrDefault(emptyList())
            }.also { camera2Inventory = it }
        }
        if (discoveredCamera2.isNotEmpty()) {
            android.util.Log.i(
                "FUJI_CAMERA2",
                "Discovered ${discoveredCamera2.size} logical/physical camera entries"
            )
            discoveredCamera2.forEach { entry ->
                android.util.Log.i(
                    "FUJI_CAMERA2_CAPABILITY",
                    "id=${entry.id} parent=${entry.parentId ?: "none"} facing=${entry.facing} " +
                        "jpegMax=${entry.maxJpegSize ?: "?"} rawMax=${entry.maxRawSize ?: "?"} " +
                        "maximumResolutionJpeg=${entry.maximumResolutionJpegSize ?: "n/a"} " +
                        "maximumResolutionRaw=${entry.maximumResolutionRawSize ?: "n/a"} " +
                        "hqNoiseReduction=${entry.supportsHighQualityNoiseReduction} " +
                        "hqEdge=${entry.supportsHighQualityEdge}"
                )
            }
        }
        val bindGeneration = ++cameraBindGeneration
        android.util.Log.i(
            "FUJI_CAMERA_REBIND",
            "START generation=$bindGeneration facing=${if (front) "FRONT" else "BACK"} " +
                "mode=$mode ratioIndex=$ratioIdx rotation=$targetRotation renderEngine=$renderEngine " +
                "livePhoto=$livePhotoEnabled nightShot=$nightShotMode burst=$burstMode"
        )
        // Hold the last verified LCD frame across CameraX graph/surface replacement.
        previewLiveFrameValidated = false
        // Disable shutter immediately while the old UseCaseGroup is being replaced.
        camera = null
        imageCapture = null
        videoCaptureUseCase = null
        activeCameraDetails = null
        activePhysicalCameraDetails = emptyList()
        nightExtensionActive = false
        captureSetupReady = false
        preserveUltraHdrOutput = false
        previewUseCase = null
        analysisUseCase = null
        analysisFrameAnalyzer = null
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener(providerListener@{
            try {
            if (bindGeneration != cameraBindGeneration) return@providerListener
            val provider = runCatching { future.get() }.getOrNull() ?: return@providerListener
            if (bindGeneration != cameraBindGeneration) return@providerListener
            val extensionsFuture = ExtensionsManager.getInstanceAsync(context, provider)
            extensionsFuture.addListener(extensionListener@{
                try {
            if (bindGeneration != cameraBindGeneration) return@extensionListener
            val extensionsManager = runCatching { extensionsFuture.get() }.getOrNull()
            val defaultSelector = if (front) CameraSelector.DEFAULT_FRONT_CAMERA
                else CameraSelector.DEFAULT_BACK_CAMERA
            val defaultCameraInfo = runCatching {
                defaultSelector.filter(provider.availableCameraInfos).firstOrNull()
            }.getOrNull()
            // CameraX must expose the mapping before an ID can be used for a route.
            // No numeric/default CameraManager fallback is allowed here.
            val defaultCameraId = defaultCameraInfo?.let { CameraKit.cameraIdOf(it) }

            if (front) {
                zoomDefaultCameraId = defaultCameraId
                zoomCameraLensOptions = emptyList()
                if (zoomPreferredCameraId != null) {
                    zoomPreferredCameraId = null
                    return@extensionListener
                }
            } else {
                zoomDefaultCameraId = defaultCameraId
                val accessibleBackLenses = provider.availableCameraInfos.mapNotNull { info ->
                    val id = CameraKit.cameraIdOf(info)
                        ?: return@mapNotNull null
                    val details = discoveredCamera2.firstOrNull {
                        it.id == id && it.parentId == null && it.facing == "BACK"
                    } ?: return@mapNotNull null
                    // Only route to a camera that can produce ordinary JPEG stills.
                    // Depth-only/metadata-only IDs remain visible in CameraIdList but
                    // must never become a photo zoom target.
                    val hasBackwardCompatibleStill = details.supportsBackwardCompatibleStill
                    if (!hasBackwardCompatibleStill) return@mapNotNull null
                    val equivalent = details.eq35Mm ?: details.eq35MmMaximum
                        ?: return@mapNotNull null
                    val zoomState = info.zoomState.value
                    ZoomCameraLensOption(
                        cameraId = id,
                        equivalent35Mm = equivalent,
                        minimumZoomRatio = zoomState?.minZoomRatio ?: 1f,
                        maximumZoomRatio = zoomState?.maxZoomRatio ?: 1f
                    )
                }.distinctBy { it.cameraId }
                zoomCameraLensOptions = accessibleBackLenses
                val defaultDetails = discoveredCamera2.firstOrNull {
                    it.id == defaultCameraId && it.parentId == null && it.facing == "BACK"
                }
                val mainEquivalent = Camera2Info.opticalZoomAssessment(
                    logical = defaultDetails,
                    physical = emptyList(),
                    inventory = discoveredCamera2
                ).mainEquivalent35Mm ?: defaultDetails?.eq35Mm
                val savedRoute = if (xHalfModeEnabled) {
                    null
                } else {
                    resolveIndependentZoomCameraRoute(
                        requestedTotalZoomRatio = zoomSel,
                        defaultCameraId = defaultCameraId,
                        mainEquivalent35Mm = mainEquivalent,
                        availableLenses = accessibleBackLenses,
                        activeCameraId = zoomPreferredCameraId ?: defaultCameraId
                    )
                }
                val desiredSavedCameraId = if (xHalfModeEnabled) null
                    else savedRoute?.cameraId?.takeIf { it != defaultCameraId }
                if (desiredSavedCameraId != zoomPreferredCameraId) {
                    // Re-enter this bind effect with the correct public tele camera selected.
                    zoomPreferredCameraId = desiredSavedCameraId
                    android.util.Log.i(
                        "FUJI_ZOOM_LENS_ROUTE",
                        "RESTORE_ROUTE requested=$zoomSel cameraId=${desiredSavedCameraId ?: defaultCameraId ?: "default"}"
                    )
                    return@extensionListener
                }
            }

            val preferredCameraSelector = (if (xHalfModeEnabled) null else zoomPreferredCameraId)
                ?.takeIf { preferredId -> provider.availableCameraInfos.any { info ->
                    CameraKit.cameraIdOf(info) == preferredId
                } }
                ?.let { preferredId ->
                    runCatching {
                        CameraSelector.Builder()
                            .addCameraFilter { cameraInfos ->
                                cameraInfos.filter { info ->
                                    CameraKit.cameraIdOf(info) == preferredId
                                }
                            }
                            .build()
                    }.getOrNull()
                }
            val baseSelector = preferredCameraSelector ?: defaultSelector
            val activeFacingId = runCatching {
                baseSelector.filter(provider.availableCameraInfos)
                    .firstOrNull()
                    ?.let { CameraKit.cameraIdOf(it) }
            }.getOrNull() ?: defaultCameraId
            val selectedCameraInfo = provider.availableCameraInfos.firstOrNull { info ->
                CameraKit.cameraIdOf(info) == activeFacingId
            }
            val rawSupportedFormats = selectedCameraInfo?.let { cameraInfo ->
                runCatching {
                    ImageCapture.getImageCaptureCapabilities(cameraInfo).supportedOutputFormats
                }.getOrDefault(emptySet())
            }.orEmpty()
            val rawCaptureRequested = !nativeImageProcessingEnabled && !livePhotoEnabled &&
                mode == "Pro" && nightShotMode == "off" &&
                lunaNovaMode == LunaNovaCapturePolicy.MODE_OFF &&
                !uhdCaptureEnabled && !fhdCaptureEnabled && !uhdPlusCaptureEnabled &&
                rawCaptureMode == "raw"
            val requestedRawFormat = when (rawCaptureMode) {
                "raw" -> ImageCapture.OUTPUT_FORMAT_RAW
                else -> ImageCapture.OUTPUT_FORMAT_JPEG
            }
            val rawCaptureFormat = if (
                rawCaptureRequested && requestedRawFormat in rawSupportedFormats
            ) requestedRawFormat else ImageCapture.OUTPUT_FORMAT_JPEG
            val rawCaptureActive = rawCaptureFormat == ImageCapture.OUTPUT_FORMAT_RAW ||
                rawCaptureFormat == ImageCapture.OUTPUT_FORMAT_RAW_JPEG
            if (rawCaptureRequested && !rawCaptureActive) {
                localizedToast(
                    context,
                    "Camera này không hỗ trợ RAW/Luna Nova 1 đồng thời. Không thể dùng chế độ RAW đã chọn.",
                    Toast.LENGTH_LONG
                ).show()
            }
            val hardwareLevel = activeFacingId?.let { id ->
                runCatching {
                    CameraEnumerator.requireCharacteristics(context, id)
                        .get(CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL)
                }.getOrNull()
            }
            // HDR Extension is enabled only when the camera can also keep ImageAnalysis.
            // Limited/Legacy devices use the JPEG_R path instead so histogram and metering remain available.
            val analysisCompatibleHardware = hardwareLevel == CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_FULL ||
                hardwareLevel == CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_3
            softwareHdrFallback = false
            // Prefer the OEM AUTO extension, then HDR, while Native Image Processing is active.
            // NO-HDR policy: standard camera ISP path only; do not enable vendor HDR/Auto extension.
            val nativeProcessingExtensionMode: Int? = null
            val nativeProcessingExtensionSelector = nativeProcessingExtensionMode?.let { extensionMode ->
                runCatching {
                    extensionsManager!!.getExtensionEnabledCameraSelector(baseSelector, extensionMode)
                }.onFailure {
                    android.util.Log.w("FUJI_NATIVE_IMAGE", "OEM extension selector unavailable", it)
                }.getOrNull()
            }
            var nativeProcessingExtensionActive = nativeProcessingExtensionSelector != null
            val nativeProcessingAnalysisSupported = nativeProcessingExtensionMode?.let { extensionMode ->
                runCatching {
                    extensionsManager?.isImageAnalysisSupported(baseSelector, extensionMode) == true
                }.getOrDefault(false)
            } ?: true
            if (nativeImageProcessingEnabled && nativeProcessingExtensionActive) {
                android.util.Log.i(
                    "FUJI_NATIVE_IMAGE",
                    "Using OEM CameraX extension mode=" + nativeProcessingExtensionMode
                )
            } else if (nativeImageProcessingEnabled) {
                android.util.Log.i(
                    "FUJI_NATIVE_IMAGE",
                    "No OEM AUTO/HDR extension exposed; using the device camera's default ISP JPEG pipeline"
                )
            }
            // NightShot deliberately captures ordinary zero-EV auto-exposed frames and stacks them
            // in software. Do not enable the vendor NIGHT extension: some HALs turn it into a
            // single high-gain/long-shutter exposure, which is not the requested behaviour.
            nightExtensionActive = false
            // HDR capture, HDR bracket and Ultra HDR are disabled. LunaNova uses same-exposure frames only.
            val hdrCaptureRequested = false
            var hdrExtensionActive = false
            var selector = nativeProcessingExtensionSelector ?: baseSelector
            provider.unbindAll()
            camera = null
            imageCapture = null

            val rotation = targetRotation
            // Match CameraX Preview/ImageCapture crop geometry to the selected frame ratio.
            // aspectRatioForOrientation returns image height / width for the current grip.
            // Freeze the ViewPort's sensor-space crop at bind time. Later orientation changes
            // rotate existing use cases via setTargetRotation() while preserving the same sensor FOV.
            // Fixed 3:4 Preview crop for X Half. ImageCapture still follows the physical
            // targetRotation below, so saved photos change orientation without rotating UI.
            val selectedHeightOverWidth = if (xHalfModeEnabled) {
                XHalfModePolicy.OUTPUT_HEIGHT_OVER_WIDTH
            } else aspectRatioForOrientation(ratioIdx, isLandscape)
            val ratio = Rational(
                1000,
                (selectedHeightOverWidth * 1000f).roundToInt().coerceAtLeast(1)
            )
            // Updated after CameraX binds so live capture results use the actual logical camera,
            // not an assumed or numerically guessed camera ID.
            var activeCameraCharacteristics: CameraCharacteristics? = null
            var faceSensorToDisplayRotation = 0

            fun bindCapture(
                outputFormat: Int,
                livePhotoResolutionPixels: Long = 48_000_000L
            ) {
                var lastFaceTrackAtMs = 0L
                var lastFaceAfAtMs = 0L
                var lastFaceAfTarget: Offset? = null
                var lastLowLightAfLuma = Float.NaN

                fun publishDetectedFace(
                    center: Offset,
                    size: Offset,
                    eyeCenter: Offset?,
                    leftEyeCenter: Offset?,
                    rightEyeCenter: Offset?,
                    now: Long,
                    trackingId: Int? = null
                ) {
                    // Tracking continuity and face selection remain in camera-normalized space.
                    // Only the overlay is transformed to match the additional digital crop.
                    val digitalCropScale = digitalZoomCropScaleState.value
                    val smoothed = faceTrackSmoother.onFaceDetected(
                        center, size, eyeCenter, trackingId, now
                    ) ?: return
                    val displayedCenter = cameraPointToDigitalPreview(smoothed.center, digitalCropScale)
                    val displayedSize = cameraBoxSizeToDigitalPreview(smoothed.size, digitalCropScale)
                    val displayedEye = smoothed.eyeCenter?.let {
                        cameraPointToDigitalPreview(it, digitalCropScale)
                    }
                    val displayedLeftEye = leftEyeCenter?.let {
                        cameraPointToDigitalPreview(it, digitalCropScale)
                    }
                    val displayedRightEye = rightEyeCenter?.let {
                        cameraPointToDigitalPreview(it, digitalCropScale)
                    }
                    val uiCenterMoved = now - lastFaceTrackAtMs >= 40L
                    if (uiCenterMoved) {
                        lastFaceTrackAtMs = now
                        scope.launch(Dispatchers.Main) {
                            faceTrackCenterState.value = displayedCenter
                            faceTrackSizeState.value = displayedSize
                            faceEyeCenterState.value = if (faceTrackingModeState.value == "face_eye") displayedEye else null
                            faceLeftEyeCenterState.value = if (faceTrackingModeState.value == "face_eye") displayedLeftEye else null
                            faceRightEyeCenterState.value = if (faceTrackingModeState.value == "face_eye") displayedRightEye else null
                        }
                    }
                    val focusTargetCamera = if (faceTrackingModeState.value == "face_eye") {
                        smoothed.eyeCenter ?: smoothed.center
                    } else smoothed.center
                    val focusTargetDisplay = cameraPointToDigitalPreview(
                        focusTargetCamera,
                        digitalCropScale
                    )
                    if (now < manualAfOverrideUntilMsState.value) {
                        lastFaceAfTarget = null
                        return
                    }
                    val previousTarget = lastFaceAfTarget
                    val lowLightAfActive = lowLightDetectedState.value || lowLightIsoState.value
                    val movedEnough = previousTarget == null ||
                        kotlin.math.abs(previousTarget.x - focusTargetCamera.x) +
                        kotlin.math.abs(previousTarget.y - focusTargetCamera.y) >
                        lowLightAfMovementThreshold(lowLightAfActive)
                    val currentLuma = lowLightMeanLumaState.floatValue
                    val luminanceSceneChanged = lowLightLuminanceSceneChanged(
                        lastLowLightAfLuma,
                        currentLuma,
                        lowLightAfActive
                    )
                    val gyroMovementDetected = lowLightAfActive && lowLightGyroMovingState.value
                    if ((movedEnough || luminanceSceneChanged || gyroMovementDetected) &&
                        now - lastFaceAfAtMs >= lowLightAfRetryIntervalMs(lowLightAfActive) &&
                        !focusLockedState.value && manualFocusState.value <= 0f && proAfModeState.value != "MF"
                    ) {
                        lastFaceAfAtMs = now
                        lastFaceAfTarget = focusTargetCamera
                        if (lowLightAfActive) lastLowLightAfLuma = currentLuma
                        scope.launch(Dispatchers.Main) {
                            val previewWidth = previewView.width
                            val previewHeight = previewView.height
                            if (previewWidth > 0 && previewHeight > 0) {
                                centerAfStatus = 0
                                runCatching {
                                    val afPointSize = CameraAfAreaSize.fromPreference(
                                        appPrefs.getString("af_area_size", "l")
                                    ).focusPointSize
                                    val point = previewView.meteringPointFactory.createPoint(
                                        focusTargetCamera.x * previewWidth,
                                        focusTargetCamera.y * previewHeight,
                                        afPointSize
                                    )
                                    android.util.Log.d(
                                        "FUJI_AF_TRACE",
                                        "faceTargetDisplay=${focusTargetDisplay.x},${focusTargetDisplay.y} " +
                                            "cameraTarget=${focusTargetCamera.x},${focusTargetCamera.y} " +
                                            "digitalCrop=$digitalCropScale lowLight=$lowLightAfActive " +
                                            "gyroMotion=$gyroMovementDetected luma=$currentLuma " +
                                            "retryMs=${lowLightAfRetryIntervalMs(lowLightAfActive)}"
                                    )
                                    val action = FocusMeteringAction.Builder(
                                        point,
                                        FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
                                    ).disableAutoCancel().build()
                                    val future = camera?.cameraControl?.startFocusAndMetering(action)
                                    future?.addListener({
                                        val success = runCatching { future.get().isFocusSuccessful }.getOrDefault(false)
                                        centerAfStatus = if (success) 1 else -1
                                        if (!success) {
                                            scope.launch(Dispatchers.Main) {
                                                withFrameNanos { }
                                                withFrameNanos { }
                                                if (centerAfStatus == -1) centerAfStatus = 0
                                            }
                                        }
                                    }, mainExecutor)
                                }
                            }
                        }
                    }
                }

                fun publishMissingFace() {
                    if (faceTrackSmoother.onNoFace()) {
                        primaryEyeSelector.reset()
                        lastFaceAfTarget = null
                        scope.launch(Dispatchers.Main) {
                            faceTrackCenterState.value = null
                            faceTrackSizeState.value = null
                            faceEyeCenterState.value = null
                            faceLeftEyeCenterState.value = null
                            faceRightEyeCenterState.value = null
                            centerAfStatus = 0
                        }
                    }
                }
                val distortionModes = activeFacingId?.let { id ->
                    runCatching {
                        CameraEnumerator.requireCharacteristics(context, id)
                            .get(CameraCharacteristics.DISTORTION_CORRECTION_AVAILABLE_MODES)
                            ?.toSet()
                    }.getOrDefault(emptySet())
                }.orEmpty()
                val distortionCorrectionMode = when {
                    nativeProcessingExtensionActive -> null
                    !lensCorrectionEnabled -> CaptureRequest.DISTORTION_CORRECTION_MODE_OFF
                    distortionModes.contains(CaptureRequest.DISTORTION_CORRECTION_MODE_HIGH_QUALITY) ->
                        CaptureRequest.DISTORTION_CORRECTION_MODE_HIGH_QUALITY
                    distortionModes.contains(CaptureRequest.DISTORTION_CORRECTION_MODE_FAST) ->
                        CaptureRequest.DISTORTION_CORRECTION_MODE_FAST
                    else -> null
                }
                val aberrationModes = activeFacingId?.let { id ->
                    runCatching {
                        CameraEnumerator.requireCharacteristics(context, id)
                            .get(CameraCharacteristics.COLOR_CORRECTION_AVAILABLE_ABERRATION_MODES)
                            ?.toSet()
                    }.getOrDefault(emptySet())
                }.orEmpty()
                val aberrationCorrectionMode = when {
                    nativeProcessingExtensionActive -> null
                    !lensCorrectionEnabled -> CaptureRequest.COLOR_CORRECTION_ABERRATION_MODE_OFF
                    aberrationModes.contains(CaptureRequest.COLOR_CORRECTION_ABERRATION_MODE_HIGH_QUALITY) ->
                        CaptureRequest.COLOR_CORRECTION_ABERRATION_MODE_HIGH_QUALITY
                    aberrationModes.contains(CaptureRequest.COLOR_CORRECTION_ABERRATION_MODE_FAST) ->
                        CaptureRequest.COLOR_CORRECTION_ABERRATION_MODE_FAST
                    else -> null
                }
                val shadingModes = activeFacingId?.let { id ->
                    runCatching {
                        CameraEnumerator.requireCharacteristics(context, id)
                            .get(CameraCharacteristics.SHADING_AVAILABLE_MODES)
                            ?.toSet()
                    }.getOrDefault(emptySet())
                }.orEmpty()
                val shadingCorrectionMode = when {
                    nativeProcessingExtensionActive -> null
                    !lensCorrectionEnabled -> CaptureRequest.SHADING_MODE_OFF
                    shadingModes.contains(CaptureRequest.SHADING_MODE_HIGH_QUALITY) ->
                        CaptureRequest.SHADING_MODE_HIGH_QUALITY
                    shadingModes.contains(CaptureRequest.SHADING_MODE_FAST) ->
                        CaptureRequest.SHADING_MODE_FAST
                    else -> null
                }
                // The app and live viewfinder stay landscape-locked. Only ImageCapture
                // receives the physical targetRotation; preview/analysis use display rotation.
                val graphTargetRotation = initialDeviceRotation
                val previewBuilder = Preview.Builder().setTargetRotation(graphTargetRotation)
                val advertisedPreviewFpsRanges = activeFacingId?.let { id ->
                    runCatching {
                        CameraEnumerator.requireCharacteristics(context, id)
                            .get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)
                            ?.map { range -> PreviewFpsRange(range.lower, range.upper) }
                            .orEmpty()
                    }.onFailure {
                        android.util.Log.w("FUJI_PREVIEW_FPS", "Could not read Camera2 AE FPS ranges", it)
                    }.getOrDefault(emptyList())
                }.orEmpty()
                val activeStreamDurations = activeFacingId?.let { id ->
                    runCatching {
                        val streamMap = CameraEnumerator.requireCharacteristics(context, id)
                            .get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
                        streamMap?.getOutputSizes(android.graphics.SurfaceTexture::class.java)
                            .orEmpty()
                            .mapNotNull { size ->
                                streamMap?.let {
                                    runCatching {
                                        it.getOutputMinFrameDuration(android.graphics.SurfaceTexture::class.java, size)
                                    }.getOrNull()
                                }
                            }
                    }.getOrDefault(emptyList())
                }.orEmpty()
                val activeCameraFpsModes = supportedPreviewFpsModes(advertisedPreviewFpsRanges, activeStreamDurations)
                // Prefer an exact 30 FPS preview whenever the active camera stream advertises it.
                // If unavailable, use the highest real supported mode; never invent a range.
                val activePreviewFpsMode = if ("30" in activeCameraFpsModes) "30"
                    else highestSupportedPreviewFpsMode(activeCameraFpsModes)
                // Do not overwrite the saved request when this camera lacks it.
                // activePreviewFpsMode is a session-only fallback; another camera can restore the preference.
                val fpsSelection = selectPreviewFpsRange(activePreviewFpsMode, advertisedPreviewFpsRanges)
                fpsSelection.range?.let { selectedRange ->
                    Camera2Interop.Extender(previewBuilder).setCaptureRequestOption(
                        CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE,
                        android.util.Range(selectedRange.lower, selectedRange.upper)
                    )
                }
                scope.launch(Dispatchers.Main.immediate) {
                    previewFpsTarget = fpsSelection.targetFps?.toFloat() ?: Float.NaN
                    android.util.Log.i(
                        "FUJI_PREVIEW_FPS",
                        "mode=" + activePreviewFpsMode +
                            " selected=" + (fpsSelection.range?.let { it.lower.toString() + ".." + it.upper } ?: "none") +
                            " target=" + (fpsSelection.targetFps?.toString() ?: "none") +
                            " fallback=" + fpsSelection.fellBack +
                            " reason=" + fpsSelection.reason
                    )
                }
                if (distortionCorrectionMode != null &&
                    distortionModes.contains(distortionCorrectionMode)
                ) {
                    Camera2Interop.Extender(previewBuilder)
                        .setCaptureRequestOption(CaptureRequest.DISTORTION_CORRECTION_MODE, distortionCorrectionMode)
                }
                if (aberrationCorrectionMode != null &&
                    aberrationModes.contains(aberrationCorrectionMode)
                ) {
                    Camera2Interop.Extender(previewBuilder)
                        .setCaptureRequestOption(CaptureRequest.COLOR_CORRECTION_ABERRATION_MODE, aberrationCorrectionMode)
                }
                if (shadingCorrectionMode != null && shadingModes.contains(shadingCorrectionMode)) {
                    Camera2Interop.Extender(previewBuilder)
                        .setCaptureRequestOption(CaptureRequest.SHADING_MODE, shadingCorrectionMode)
                }
                var lastAfTraceAtMs = 0L
                val lastLiveExposureUiPublishAtMs = java.util.concurrent.atomic.AtomicLong(0L)
                var lastReportedZoomRatioForUi = Float.NaN
                if (!hdrExtensionActive && !nightExtensionActive && !nativeProcessingExtensionActive) Camera2Interop.Extender(previewBuilder).setSessionCaptureCallback(
                    object : CameraCaptureSession.CaptureCallback() {
                        override fun onCaptureCompleted(
                            session: CameraCaptureSession,
                            request: CaptureRequest,
                            result: TotalCaptureResult
                        ) {
                            val live = Camera2Info.readLive(result, activeCameraCharacteristics)
                            live.iso?.let {
                                deepBurstIso.set(it)
                                latestCamera2Iso.set(it)
                            }
                            live.shutterNs?.let {
                                deepBurstExposureNs.set(clampCameraShutterExposureNs(it))
                                latestCamera2ShutterNs.set(it)
                            }
                            val liveUiNowMs = SystemClock.elapsedRealtime()
                            val previousLiveUiPublishAtMs = lastLiveExposureUiPublishAtMs.get()
                            if (shouldPublishLiveExposureUi(
                                    previousLiveUiPublishAtMs,
                                    liveUiNowMs
                                ) &&
                                lastLiveExposureUiPublishAtMs.compareAndSet(
                                    previousLiveUiPublishAtMs,
                                    liveUiNowMs
                                )
                            ) {
                                val liveIsoSnapshot = latestCamera2Iso.get()
                                val liveShutterSnapshot = latestCamera2ShutterNs.get()
                                val liveApertureSnapshot = live.aperture
                                mainExecutor.execute {
                                    val displayIso = if (manualIsoEnabled) manualIso else liveIsoSnapshot
                                    if (!manualIsoEnabled) {
                                        cameraUiIsoText.value = displayIso.takeIf { it > 0 }
                                            ?.let { "ISO $it" } ?: "ISO AUTO"
                                    }
                                    val displayShutter = if (manualShutterEnabled) {
                                        manualShutterNs
                                    } else {
                                        liveShutterSnapshot
                                    }
                                    if (!manualShutterEnabled) {
                                        cameraUiShutterText.value = if (displayShutter > 0L) {
                                            val seconds = displayShutter / 1_000_000_000.0
                                            if (seconds >= 0.5) "%.1f\"".format(Locale.US, seconds)
                                            else "1/${(1.0 / seconds).roundToInt()}"
                                        } else "AUTO"
                                    }
                                    val isoRange = cameraUiIsoRange.get()
                                    if (isoRange != null) {
                                        val low = isoRange.lower.coerceAtLeast(1)
                                        val high = isoRange.upper.coerceAtLeast(low)
                                        cameraUiIsoFraction.floatValue =
                                            if (high > low && displayIso > 0) {
                                                (ln(displayIso.coerceIn(low, high).toDouble() / low) /
                                                    ln(high.toDouble() / low)).toFloat().coerceIn(0f, 1f)
                                            } else 0.5f
                                    }
                                    val shutterRange = cameraUiShutterRange.get()
                                    if (shutterRange != null) {
                                        val low = shutterRange.lower.coerceAtLeast(1L)
                                        val high = shutterRange.upper.coerceAtLeast(low)
                                        cameraUiShutterFraction.floatValue =
                                            if (high > low && displayShutter > 0L) {
                                                (ln(displayShutter.coerceIn(low, high).toDouble() / low) /
                                                    ln(high.toDouble() / low)).toFloat().coerceIn(0f, 1f)
                                            } else 0.5f
                                    }
                                    liveApertureSnapshot?.let { if (apertureValue != it) apertureValue = it }
                                }
                            }
                            val sensorTimestampNs = result.get(CaptureResult.SENSOR_TIMESTAMP)
                            if (sensorTimestampNs != null) {
                                val measuredFps = previewFpsEstimator.add(
                                    sensorTimestampNs,
                                    SystemClock.elapsedRealtime()
                                )
                                if (measuredFps != null) {
                                    scope.launch(Dispatchers.Main.immediate) {
                                        measuredPreviewFps = measuredFps
                                        android.util.Log.d(
                                            "FUJI_PREVIEW_FPS",
                                            "sensorTimestampNs=" + sensorTimestampNs +
                                                " fps=" + String.format(java.util.Locale.US, "%.2f", measuredFps)
                                        )
                                    }
                                }
                            }
                            val afRegions = request.get(CaptureRequest.CONTROL_AF_REGIONS).orEmpty()
                            val afState = result.get(CaptureResult.CONTROL_AF_STATE)
                            val afNowMs = SystemClock.elapsedRealtime()
                            if (afNowMs - lastAfTraceAtMs >= 250L &&
                                (afRegions.isNotEmpty() || afState != null)
                            ) {
                                lastAfTraceAtMs = afNowMs
                                val activeArray = activeCameraCharacteristics
                                    ?.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE)
                                val regionText = afRegions.joinToString(";") { region ->
                                    "${region.rect.toShortString()}@w${region.meteringWeight}"
                                }.ifBlank { "none" }
                                val stateText = when (afState) {
                                    CaptureResult.CONTROL_AF_STATE_INACTIVE -> "INACTIVE"
                                    CaptureResult.CONTROL_AF_STATE_PASSIVE_SCAN -> "PASSIVE_SCAN"
                                    CaptureResult.CONTROL_AF_STATE_PASSIVE_FOCUSED -> "PASSIVE_FOCUSED"
                                    CaptureResult.CONTROL_AF_STATE_ACTIVE_SCAN -> "ACTIVE_SCAN"
                                    CaptureResult.CONTROL_AF_STATE_FOCUSED_LOCKED -> "FOCUSED_LOCKED"
                                    CaptureResult.CONTROL_AF_STATE_NOT_FOCUSED_LOCKED -> "NOT_FOCUSED_LOCKED"
                                    CaptureResult.CONTROL_AF_STATE_PASSIVE_UNFOCUSED -> "PASSIVE_UNFOCUSED"
                                    else -> "UNKNOWN"
                                }
                                android.util.Log.d(
                                    "FUJI_AF_TRACE",
                                    "cameraId=${activeCameraDetails?.id ?: "unknown"} " +
                                        "activeArray=${activeArray?.toShortString() ?: "unknown"} " +
                                        "regions=$regionText afState=$stateText"
                                )
                            }
                            val resultControlZoomRatio = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                result.get(CaptureResult.CONTROL_ZOOM_RATIO)
                            } else {
                                null
                            }
                            val resultCropRegion = result.get(CaptureResult.SCALER_CROP_REGION)
                            val activeArrayWidth = activeCameraCharacteristics
                                ?.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE)
                                ?.width()
                            val cameraXZoomFallback = camera?.cameraInfo?.zoomState?.value?.zoomRatio
                            val reportedZoomRatio = resolveCaptureZoomRatio(
                                controlZoomRatio = resultControlZoomRatio,
                                activeArrayWidth = activeArrayWidth,
                                cropRegionWidth = resultCropRegion?.width(),
                                fallbackZoomRatio = cameraXZoomFallback
                            )
                            if (reportedZoomRatio != null &&
                                (!lastReportedZoomRatioForUi.isFinite() ||
                                    kotlin.math.abs(reportedZoomRatio - lastReportedZoomRatioForUi) >= 0.002f)
                            ) {
                                lastReportedZoomRatioForUi = reportedZoomRatio
                                mainExecutor.execute { zoomFromCaptureResult = reportedZoomRatio }
                            }
                            val shouldUseCamera2Faces = faceTrackingEnabledState.value &&
                                faceTrackingModeState.value == "face" &&
                                hardwareFaceDetectionAvailableState.value
                            if (shouldUseCamera2Faces) {
                                val detectedFaces = result.get(CaptureResult.STATISTICS_FACES)
                                val crop = result.get(CaptureResult.SCALER_CROP_REGION)
                                    ?: activeCameraCharacteristics?.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE)
                                val candidates = if (crop != null && crop.width() > 0 && crop.height() > 0) {
                                    detectedFaces.orEmpty().filter { it.score >= 50 }.map { face ->
                                        val bounds = face.bounds
                                        val center = rotateFacePoint(
                                            (bounds.centerX() - crop.left).toFloat() / crop.width(),
                                            (bounds.centerY() - crop.top).toFloat() / crop.height(),
                                            faceSensorToDisplayRotation,
                                            front
                                        )
                                        val size = rotateFaceSize(
                                            bounds.width().toFloat() / crop.width(),
                                            bounds.height().toFloat() / crop.height(),
                                            faceSensorToDisplayRotation
                                        )
                                        FaceTrackCandidate(
                                            value = face,
                                            center = center,
                                            size = size,
                                            area = bounds.width().toFloat() * bounds.height(),
                                            trackingId = face.id.takeIf { it >= 0 }
                                        )
                                    }
                                } else emptyList()
                                val bestCandidate = chooseFaceTrackCandidate(
                                    candidates,
                                    faceTrackSmoother.current(),
                                    preferredFaceCenterState.value
                                )
                                val bestFace = bestCandidate?.value
                                if (bestFace != null && bestCandidate != null &&
                                    crop != null && crop.width() > 0 && crop.height() > 0
                                ) {
                                    val center = bestCandidate.center
                                    val size = bestCandidate.size
                                    val faceTimestamp = SystemClock.elapsedRealtime()
                                    // Camera2 is used for FACE-only mode; FACE+EYE takes the
                                    // ML Kit contour path above, where individual eye areas exist.
                                    publishDetectedFace(
                                        center,
                                        size,
                                        null,
                                        null,
                                        null,
                                        faceTimestamp,
                                        bestCandidate.trackingId
                                    )
                                } else {
                                    publishMissingFace()
                                }
                            } else if (!faceTrackingEnabledState.value) {
                                faceTrackSmoother.reset()
                            }
                            live.activePhysicalCameraId?.let { id ->
                                if (activePhysicalCameraId != id) {
                                    mainExecutor.execute {
                                        if (activePhysicalCameraId != id) activePhysicalCameraId = id
                                    }
                                }
                            }
                            live.iso?.let { liveIso ->
                                val wasLowLightIso = lowLightIsoState.value
                                val nextLowLightIso = if (wasLowLightIso) {
                                    liveIso > Tuning.LOW_LIGHT_ISO_EXIT
                                } else {
                                    liveIso >= Tuning.LOW_LIGHT_ISO_ENTER
                                }
                                if (nextLowLightIso != wasLowLightIso) {
                                    mainExecutor.execute {
                                        if (lowLightIsoActive != nextLowLightIso) {
                                            lowLightIsoActive = nextLowLightIso
                                            android.util.Log.i(
                                                "FUJI_AF",
                                                "Low-light ISO hysteresis active=$nextLowLightIso iso=$liveIso"
                                            )
                                        }
                                    }
                                }
                            }
                            // Camera2 results can arrive after the user's command; keep evIndex authoritative.
                        }
                    }
                )
                val preview = previewBuilder.build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }
                val lunaNovaRequestedInPrefs = !nativeImageProcessingEnabled && !livePhotoEnabled &&
                    appPrefs.getString("lunanova_mode", "off") != "off"
                val preferQualityForOrdinaryStill = outputFormat == ImageCapture.OUTPUT_FORMAT_JPEG &&
                    !rawCaptureActive && !livePhotoEnabled && !lunaNovaRequestedInPrefs &&
                    !(mode == "Pro" && nightShotMode != "off") &&
                    !uhdCaptureEnabled && !fhdCaptureEnabled && !uhdPlusCaptureEnabled &&
                    !hdrExtensionActive && !nightExtensionActive && !nativeProcessingExtensionActive
                val captureBuilder = ImageCapture.Builder()
                    .also { builder ->
                        if (distortionCorrectionMode != null &&
                            distortionModes.contains(distortionCorrectionMode)
                        ) {
                            Camera2Interop.Extender(builder)
                                .setCaptureRequestOption(CaptureRequest.DISTORTION_CORRECTION_MODE, distortionCorrectionMode)
                        }
                        if (aberrationCorrectionMode != null &&
                            aberrationModes.contains(aberrationCorrectionMode)
                        ) {
                            Camera2Interop.Extender(builder)
                                .setCaptureRequestOption(CaptureRequest.COLOR_CORRECTION_ABERRATION_MODE, aberrationCorrectionMode)
                        }
                        if (shadingCorrectionMode != null && shadingModes.contains(shadingCorrectionMode)) {
                            Camera2Interop.Extender(builder)
                                .setCaptureRequestOption(CaptureRequest.SHADING_MODE, shadingCorrectionMode)
                        }
                    }
                    .setCaptureMode(
                        when {
                            preferQualityForOrdinaryStill -> ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY
                            !rawCaptureActive && !livePhotoEnabled -> ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY
                            else -> ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY
                        }
                    )
                    .setTargetRotation(rotation)
                val zslSupported = runCatching {
                    // Ask CameraX for the exact capability it uses to activate its ZSL capture path.
                    provider.getCameraInfo(selector).isZslSupported()
                }.onFailure {
                    android.util.Log.w("FUJI_CAPTURE", "CameraX ZSL capability query failed; using latency fallback", it)
                }.getOrDefault(false)
                val softwareStackCaptureRequested = !rawCaptureActive && !livePhotoEnabled &&
                    (lunaNovaRequestedInPrefs || (mode == "Pro" && nightShotMode != "off"))
                val filterPresetForCapture = (appPrefs.getString("selected_filter", "None") ?: "None").trim()
                val filmLookRequestedForCapture = !isNeutralFilmLookPreset(filterPresetForCapture)
                val postCaptureProcessingRequested = WatermarkPreferences.isEnabled(appPrefs) ||
                    filmLookRequestedForCapture
                val zslRequestAllowed = LunaNovaCapturePolicy.shouldEnableCamera2Zsl(
                    zslSupported = zslSupported,
                    multiFrameStackSelected = softwareStackCaptureRequested,
                    postCaptureProcessingRequested = postCaptureProcessingRequested,
                    rawCaptureActive = rawCaptureActive,
                    livePhotoEnabled = livePhotoEnabled,
                    oemExtensionActive = hdrExtensionActive || nightExtensionActive ||
                        nativeProcessingExtensionActive
                )
                if (zslRequestAllowed) {
                    Camera2Interop.Extender(captureBuilder)
                        .setCaptureRequestOption(CaptureRequest.CONTROL_ENABLE_ZSL, true)
                    android.util.Log.i("FUJI_CAPTURE", "Camera2 ZSL interop request enabled for eligible ordinary still; CameraX/HAL may still decline it")
                } else if (softwareStackCaptureRequested || postCaptureProcessingRequested) {
                    // Keep the same CameraX CameraGraph bound for the whole eight/five-frame
                    // queue. ZSL uses a reprocessing graph that has been observed to close
                    // between requests on some devices, cancelling capture on a closed graph.
                    val zslDisabledMode = when {
                        !softwareStackCaptureRequested -> "ordinary"
                        lunaNovaRequestedInPrefs -> "LunaNova"
                        else -> "Night Shot"
                    }
                    android.util.Log.i(
                        "FUJI_CAPTURE",
                        "ZSL_DISABLED_FOR_POST_CAPTURE mode=" + zslDisabledMode +
                            " watermark=" + WatermarkPreferences.isEnabled(appPrefs) +
                            " filmLook=" + filmLookRequestedForCapture +
                            " captureMode=MINIMIZE_LATENCY; graph=continuous"
                    )
                }
                if (softwareStackCaptureRequested) {
                    val stackCameraCharacteristics = activeFacingId
                        ?.takeIf { it.isNotBlank() }
                        ?.let { id -> CameraEnumerator.characteristics(context, id) }
                    val availableNoiseModes = stackCameraCharacteristics?.get(
                        CameraCharacteristics.NOISE_REDUCTION_AVAILABLE_NOISE_REDUCTION_MODES
                    )
                    val availableEdgeModes = stackCameraCharacteristics?.get(
                        CameraCharacteristics.EDGE_AVAILABLE_EDGE_MODES
                    )
                    val canUseFastNoiseReduction = availableNoiseModes?.contains(
                        CaptureRequest.NOISE_REDUCTION_MODE_FAST
                    ) == true
                    val canDisableNoiseReduction = availableNoiseModes?.contains(
                        CaptureRequest.NOISE_REDUCTION_MODE_OFF
                    ) == true
                    val canUseFastEdge = availableEdgeModes?.contains(
                        CaptureRequest.EDGE_MODE_FAST
                    ) == true
                    val stackCaptureExtender = Camera2Interop.Extender(captureBuilder)
                    val advertisedStackFpsRanges = stackCameraCharacteristics?.get(
                        CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES
                    ).orEmpty()
                    val requestedStackFpsRange = CameraBurstFpsPolicy.selectEightFpsRange(
                        advertisedStackFpsRanges.map { CameraBurstFpsRange(it.lower, it.upper) }
                    )
                    if (requestedStackFpsRange != null) {
                        stackCaptureExtender.setCaptureRequestOption(
                            CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE,
                            Range(requestedStackFpsRange.lower, requestedStackFpsRange.upper)
                        )
                        android.util.Log.i(
                            "FUJI_STACK_FPS",
                            "target=8fps requestedRange=${requestedStackFpsRange.lower}..${requestedStackFpsRange.upper} " +
                                "advertised=${advertisedStackFpsRanges.joinToString()}"
                        )
                    } else {
                        android.util.Log.w(
                            "FUJI_STACK_FPS",
                            "target=8fps unsupported by HAL advertised=${advertisedStackFpsRanges.joinToString()}; using camera default"
                        )
                    }
                    val selectedNoiseReductionMode = when {
                        canUseFastNoiseReduction -> CaptureRequest.NOISE_REDUCTION_MODE_FAST
                        canDisableNoiseReduction -> CaptureRequest.NOISE_REDUCTION_MODE_OFF
                        else -> null
                    }
                    selectedNoiseReductionMode?.let { selectedMode ->
                        stackCaptureExtender.setCaptureRequestOption(
                            CaptureRequest.NOISE_REDUCTION_MODE,
                            selectedMode
                        )
                    }
                    if (canUseFastEdge) {
                        stackCaptureExtender.setCaptureRequestOption(
                            CaptureRequest.EDGE_MODE,
                            CaptureRequest.EDGE_MODE_FAST
                        )
                    }
                    android.util.Log.i(
                        "FUJI_CAPTURE",
                        "SOFTWARE_STACK_FAST_PIPELINE noiseReduction=${when {
                            canUseFastNoiseReduction -> "FAST"
                            canDisableNoiseReduction -> "OFF"
                            else -> "HAL_DEFAULT"
                        }} " +
                            "edge=${if (canUseFastEdge) "FAST" else "HAL_DEFAULT"} zsl=$zslSupported flash=OFF"
                    )
                }
                if (outputFormat != ImageCapture.OUTPUT_FORMAT_JPEG) {
                    captureBuilder.setOutputFormat(outputFormat)
                }
                captureBuilder.setJpegQuality(when (imageQuality) {
                    "Low" -> 60
                    "Medium" -> 78
                    "High" -> 92
                    else -> 100
                })
                if (mode == "Pro" && nightShotMode == "night") {
                    Camera2Interop.Extender(captureBuilder)
                        .setCaptureRequestOption(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
                        .setCaptureRequestOption(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
                        .setCaptureRequestOption(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION, 0)
                }
                // Pro exposure is sent through dynamic CameraControl options. CameraX copies
                // repeating options into one-shot still captures; avoid stale builder values.
                val isComputationalHighResolution = !livePhotoEnabled &&
                    (lunaNovaRequestedInPrefs || uhdCaptureEnabled || fhdCaptureEnabled ||
                        uhdPlusCaptureEnabled || (mode == "Pro" && nightShotMode == "night"))
                val isOrdinaryPhotoJpeg = mode == "Pro" &&
                    (nightShotMode == "off" || livePhotoEnabled) &&
                    !rawCaptureActive && !isComputationalHighResolution
                val isSingleJpegPhotoCapture =
                    outputFormat == ImageCapture.OUTPUT_FORMAT_JPEG &&
                        !rawCaptureActive &&
                        !livePhotoEnabled &&
                        !isComputationalHighResolution &&
                        !(mode == "Pro" && nightShotMode != "off") &&
                        !hdrExtensionActive &&
                        !nightExtensionActive &&
                        !nativeProcessingExtensionActive
                if (isSingleJpegPhotoCapture) {
                    val stillCharacteristics = activeFacingId
                        ?.takeIf { it.isNotBlank() }
                        ?.let { id -> CameraEnumerator.characteristics(context, id) }
                    val availableNoiseModes = stillCharacteristics
                        ?.get(CameraCharacteristics.NOISE_REDUCTION_AVAILABLE_NOISE_REDUCTION_MODES)
                        ?.toSet().orEmpty()
                    val availableEdgeModes = stillCharacteristics
                        ?.get(CameraCharacteristics.EDGE_AVAILABLE_EDGE_MODES)
                        ?.toSet().orEmpty()
                    val availableAberrationModes = stillCharacteristics
                        ?.get(CameraCharacteristics.COLOR_CORRECTION_AVAILABLE_ABERRATION_MODES)
                        ?.toSet().orEmpty()
                    val qualityModes = selectCamera2StillCaptureQualityModes(
                        ordinarySinglePhoto = isSingleJpegPhotoCapture,
                        availableNoiseReductionModes = availableNoiseModes,
                        availableEdgeModes = availableEdgeModes,
                        highQualityNoiseReductionMode = CaptureRequest.NOISE_REDUCTION_MODE_HIGH_QUALITY,
                        highQualityEdgeMode = CaptureRequest.EDGE_MODE_HIGH_QUALITY,
                        availableAberrationModes = availableAberrationModes,
                        highQualityAberrationMode = CaptureRequest.COLOR_CORRECTION_ABERRATION_MODE_HIGH_QUALITY
                    )
                    val stillQualityExtender = Camera2Interop.Extender(captureBuilder)
                    qualityModes.noiseReduction?.let { selected ->
                        stillQualityExtender.setCaptureRequestOption(
                            CaptureRequest.NOISE_REDUCTION_MODE,
                            selected
                        )
                    }
                    qualityModes.edge?.let { selected ->
                        stillQualityExtender.setCaptureRequestOption(
                            CaptureRequest.EDGE_MODE,
                            selected
                        )
                    }
                    qualityModes.aberrationCorrection?.let { selected ->
                        stillQualityExtender.setCaptureRequestOption(
                            CaptureRequest.COLOR_CORRECTION_ABERRATION_MODE,
                            selected
                        )
                    }
                    android.util.Log.i(
                        "FUJI_STILL_QUALITY",
                        "ordinarySinglePhoto=$isSingleJpegPhotoCapture noiseReduction=" +
                            (qualityModes.noiseReduction?.toString() ?: "HAL_DEFAULT") +
                            " edge=" + (qualityModes.edge?.toString() ?: "HAL_DEFAULT") +
                            " aberration=" + (qualityModes.aberrationCorrection?.toString() ?: "HAL_DEFAULT") +
                            " advertisedNoise=$availableNoiseModes advertisedEdge=$availableEdgeModes " +
                            "advertisedAberration=$availableAberrationModes"
                    )
                }
                if (rawCaptureActive) {
                    val rawAspect = ratio.toFloat().let { if (it < 1f) 1f / it else it }
                    val nativeRawSize = preferredPhotoRawSize(context, activeFacingId, rawAspect)
                    if (nativeRawSize != null) {
                        captureBuilder.setResolutionSelector(
                            ResolutionSelector.Builder()
                                .setResolutionStrategy(
                                    ResolutionStrategy(
                                        nativeRawSize,
                                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                                    )
                                )
                                .build()
                        )
                        val rawMp = nativeRawSize.width.toLong() * nativeRawSize.height.toLong() / 1_000_000L
                        android.util.Log.i("FUJI_RAW", "Selected native RAW_SENSOR ${nativeRawSize.width}x${nativeRawSize.height} (~${rawMp}MP)")
                        if (rawMp < 48L) {
                            android.util.Log.w("FUJI_RAW", "Native RAW output is below 50MP; no DNG interpolation will be applied")
                        }
                    } else {
                        android.util.Log.w("FUJI_RAW", "No RAW_SENSOR output size exposed by this camera; keeping CameraX native RAW default")
                    }
                } else if (isOrdinaryPhotoJpeg) {
                    val nativePhotoAspect = ratio.toFloat().let { if (it < 1f) 1f / it else it }
                    val nativePhotoSize = preferredPhotoJpegSize(
                        context,
                        activeFacingId,
                        nativePhotoAspect,
                        targetPixels = if (livePhotoEnabled) livePhotoResolutionPixels else 12_500_000L
                    )
                    if (nativePhotoSize != null) {
                        captureBuilder.setResolutionSelector(
                            ResolutionSelector.Builder()
                                .setResolutionStrategy(
                                    ResolutionStrategy(
                                        nativePhotoSize,
                                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                                    )
                                )
                                .build()
                        )
                        android.util.Log.i(
                            "FUJI_PHOTO",
                            "Ordinary Photo selected native JPEG " + nativePhotoSize.width + "x" + nativePhotoSize.height
                        )
                    } else {
                        android.util.Log.w("FUJI_PHOTO", "12.5MP JPEG size unavailable; using CameraX default")
                    }
                } else if (imageQuality == "Best" || isComputationalHighResolution) {
                    captureBuilder.setResolutionSelector(
                        ResolutionSelector.Builder()
                            .setResolutionStrategy(ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY)
                            .build()
                    )
                }
                if (!hdrExtensionActive && !nightExtensionActive &&
                    nightShotMode == "star_trails" && mode == "Pro"
                ) {
                    val characteristics = activeFacingId?.let { id ->
                        CameraEnumerator.characteristics(context, id)
                    }
                    val capabilities = characteristics?.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)
                    val exposureRange = characteristics?.get(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE)
                    val sensitivityRange = characteristics?.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)
                    if (capabilities?.contains(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR) == true &&
                        exposureRange != null && sensitivityRange != null
                    ) {
                        val maxFrameDuration = characteristics.get(CameraCharacteristics.SENSOR_INFO_MAX_FRAME_DURATION)
                            ?: Long.MAX_VALUE
                        val maxSafeExposure = minOf(exposureRange.upper, maxFrameDuration)
                            .coerceAtLeast(exposureRange.lower)
                        val requestedExposure = starTrailExposureSeconds.toLong() * 1_000_000_000L
                        val exposureNs = requestedExposure.coerceIn(exposureRange.lower, maxSafeExposure)
                        val trailIso = 800.coerceIn(sensitivityRange.lower, sensitivityRange.upper)
                        Camera2Interop.Extender(captureBuilder)
                            .setCaptureRequestOption(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
                            .setCaptureRequestOption(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF)
                            .setCaptureRequestOption(CaptureRequest.SENSOR_SENSITIVITY, trailIso)
                            .setCaptureRequestOption(CaptureRequest.SENSOR_EXPOSURE_TIME, exposureNs)
                            .setCaptureRequestOption(CaptureRequest.SENSOR_FRAME_DURATION, maxOf(exposureNs, 10_000_000L))
                        val minimumFocusDistance = characteristics.get(
                            CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE
                        ) ?: 0f
                        if (minimumFocusDistance > 0f) {
                            Camera2Interop.Extender(captureBuilder)
                                .setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF)
                                .setCaptureRequestOption(CaptureRequest.LENS_FOCUS_DISTANCE, 0f)
                        }
                        android.util.Log.i(
                            "FUJI_STAR_TRAILS",
                            "Manual exposure configured: " + exposureNs + "ns, ISO=" + trailIso
                        )
                    } else {
                        android.util.Log.w("FUJI_STAR_TRAILS", "Manual sensor unavailable; using normal automatic exposure")
                    }
                }
                val capture = captureBuilder.build()
                // Torch illumination is independent from still-capture flash; do not strobe on shutter.
                capture.flashMode = ImageCapture.FLASH_MODE_OFF

                val livePhotoVideoCapture = if (livePhotoEnabled) {
                    val recorder = Recorder.Builder()
                        .setQualitySelector(
                            QualitySelector.from(
                                Quality.HD,
                                FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)
                            )
                        )
                        .build()
                    VideoCapture.withOutput(recorder).also { it.targetRotation = graphTargetRotation }
                } else null

                val analysis = ImageAnalysis.Builder()
                    .setTargetRotation(graphTargetRotation)
                    .setResolutionSelector(
                        ResolutionSelector.Builder()
                            .setResolutionStrategy(
                                ResolutionStrategy(
                                    Size(640, 480),
                                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                                )
                            )
                            .build()
                    )
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                previewUseCase = preview
                analysisUseCase = if (livePhotoVideoCapture == null &&
                    (!nativeProcessingExtensionActive || nativeProcessingAnalysisSupported)
                ) analysis else null
                var lastAnalysis = 0L
                var lastFaceDetectionStartAtMs = 0L
                var lastLensCheckAt = 0L
                var consecutiveLensWarnings = 0
                var lastLensWarningAt = 0L
                val analysisFrameHandler = ImageAnalysis.Analyzer { image ->
                    var imageReleasedByFaceDetector = false
                    try {
                        // Keep PreviewView/session alive under Settings, but suspend costly
                        // ML face detection, histogram and peaking analysis while covered.
                        if (!cameraScreenVisibleState.value || isProcessingState.value) return@Analyzer
                        // Deep Camera2 ZSL ingestion stays disabled with deepBurstEligible=false.
                        // Copying YUV frames every 160 ms had no active consumer and wasted CPU/RAM.
                        val activeFaceDetector = faceDetector.current()
                        val faceDetectionNowMs = SystemClock.elapsedRealtime()
                        if (activeFaceDetector != null &&
                            useMlFaceDetectionState.value &&
                            shouldRunFaceDetectionFrame(
                                nowMs = faceDetectionNowMs,
                                lastStartedAtMs = lastFaceDetectionStartAtMs,
                                maxFramesPerSecond = CameraAnalysisPolicy.faceDetectionFramesPerSecond(
                                    thermalStatus = thermalStatusState.value,
                                    performanceMode = performanceModeState.value
                                )
                            ) &&
                            faceDetectionBusy.compareAndSet(false, true)
                        ) {
                            lastFaceDetectionStartAtMs = faceDetectionNowMs
                            val mediaImage = image.image
                            if (mediaImage != null) {
                                val faceTask = runCatching {
                                    activeFaceDetector.process(
                                        InputImage.fromMediaImage(mediaImage, image.imageInfo.rotationDegrees)
                                    )
                                }.getOrNull()
                                if (faceTask != null) {
                                    imageReleasedByFaceDetector = true
                                    faceTask.addOnSuccessListener(analysisExecutor) { faces ->
                                        val rotation = image.imageInfo.rotationDegrees
                                        val cropRect = image.cropRect
                                        val orientedCrop = orientImageCrop(
                                            image.width,
                                            image.height,
                                            cropRect.left,
                                            cropRect.top,
                                            cropRect.right,
                                            cropRect.bottom,
                                            rotation
                                        )
                                        val frameLeft = orientedCrop?.left ?: 0
                                        val frameTop = orientedCrop?.top ?: 0
                                        val frameWidth = orientedCrop?.width ?: 0
                                        val frameHeight = orientedCrop?.height ?: 0
                                        val candidates = if (frameWidth > 0 && frameHeight > 0) {
                                            faces.mapNotNull { face ->
                                                val bounds = face.boundingBox
                                                if (bounds.width() <= 0 || bounds.height() <= 0) return@mapNotNull null
                                                val center = rotateFacePoint(
                                                    (bounds.centerX() - frameLeft) / frameWidth.toFloat(),
                                                    (bounds.centerY() - frameTop) / frameHeight.toFloat(),
                                                    0,
                                                    front
                                                )
                                                val size = rotateFaceSize(
                                                    bounds.width().toFloat() / frameWidth,
                                                    bounds.height().toFloat() / frameHeight,
                                                    0
                                                )
                                                FaceTrackCandidate(
                                                    value = face,
                                                    center = center,
                                                    size = size,
                                                    area = bounds.width().toFloat() * bounds.height(),
                                                    trackingId = face.trackingId
                                                )
                                            }
                                        } else emptyList()
                                        val bestCandidate = chooseFaceTrackCandidate(
                                            candidates,
                                            faceTrackSmoother.current(),
                                            preferredFaceCenterState.value
                                        )
                                        val best = bestCandidate?.value
                                        if (best != null && bestCandidate != null &&
                                            frameWidth > 0 && frameHeight > 0
                                        ) {
                                            val center = bestCandidate.center
                                            val size = bestCandidate.size
                                            val leftEye = best.getLandmark(FaceLandmark.LEFT_EYE)?.position
                                            val rightEye = best.getLandmark(FaceLandmark.RIGHT_EYE)?.position
                                            val faceTimestamp = SystemClock.elapsedRealtime()
                                            val leftEyeArea = eyeContourArea(
                                                best.getContour(FaceContour.LEFT_EYE)?.points?.map { Offset(it.x, it.y) }
                                            )
                                            val rightEyeArea = eyeContourArea(
                                                best.getContour(FaceContour.RIGHT_EYE)?.points?.map { Offset(it.x, it.y) }
                                            )
                                            val previousPrimaryEye = primaryEyeSelector.currentSide()
                                            val primaryEye = primaryEyeSelector.select(
                                                leftEye = leftEye?.let { Offset(it.x, it.y) },
                                                rightEye = rightEye?.let { Offset(it.x, it.y) },
                                                headYawDegrees = best.headEulerAngleY,
                                                nowMs = faceTimestamp,
                                                trackingId = bestCandidate.trackingId,
                                                leftEyeArea = leftEyeArea,
                                                rightEyeArea = rightEyeArea,
                                                leftConfidence = if (leftEyeArea != null) 1f else 0f,
                                                rightConfidence = if (rightEyeArea != null) 1f else 0f
                                            )
                                            fun mapMlKitEye(point: Offset?): Offset? = point?.let {
                                                rotateFacePoint(
                                                    (it.x - frameLeft) / frameWidth.toFloat(),
                                                    (it.y - frameTop) / frameHeight.toFloat(),
                                                    0,
                                                    front
                                                )
                                            }
                                            val selectedPrimaryEye = primaryEyeSelector.currentSide()
                                            if (previousPrimaryEye != null && selectedPrimaryEye != null &&
                                                previousPrimaryEye != selectedPrimaryEye
                                            ) {
                                                val switchRate = eyeSwitchRateTracker.recordSwitch(faceTimestamp)
                                                android.util.Log.i(
                                                    "FUJI_FACE_TRACK",
                                                    "PRIMARY_EYE_SWITCH source=MLKIT from=$previousPrimaryEye to=$selectedPrimaryEye switchesLast60s=$switchRate"
                                                )
                                            }
                                            val eye = mapMlKitEye(primaryEye)
                                            val leftEyeDisplay = mapMlKitEye(
                                                leftEye?.let { Offset(it.x, it.y) }
                                            )
                                            val rightEyeDisplay = mapMlKitEye(
                                                rightEye?.let { Offset(it.x, it.y) }
                                            )
                                            publishDetectedFace(
                                                center,
                                                size,
                                                eye,
                                                leftEyeDisplay,
                                                rightEyeDisplay,
                                                faceTimestamp,
                                                bestCandidate.trackingId
                                            )
                                        } else {
                                            publishMissingFace()
                                        }
                                    }
                                    faceTask.addOnFailureListener(analysisExecutor) {
                                        android.util.Log.w("FUJI_FACE_TRACK", "ML Kit face detector failed.", it)
                                        publishMissingFace()
                                    }
                                    faceTask.addOnCompleteListener(analysisExecutor) {
                                        faceDetectionBusy.set(false)
                                        image.close()
                                    }
                                } else {
                                    faceDetectionBusy.set(false)
                                }
                            } else {
                                faceDetectionBusy.set(false)
                            }
                        }
                        val now = SystemClock.elapsedRealtime()
                        val analysisThermalStatus = thermalStatusState.value
                        if (now - lastAnalysis >= CameraAnalysisPolicy.previewLumaSampleIntervalMs(analysisThermalStatus)) {
                            lastAnalysis = now
                            if (now - lastLensCheckAt >= 2_000L) {
                                lastLensCheckAt = now
                                if (LensDirtDetector.mayBeObscured(image)) consecutiveLensWarnings++
                                else consecutiveLensWarnings = 0
                                if (consecutiveLensWarnings >= 4 && now - lastLensWarningAt >= 45_000L) {
                                    consecutiveLensWarnings = 0
                                    lastLensWarningAt = now
                                    mainExecutor.execute {
                                        localizedToast(
                                            context,
                                            "Hình xem trước có dấu hiệu mờ. Có thể ống kính bị bẩn hoặc che khuất; hãy kiểm tra và lau kính camera.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            }

                            val plane = image.planes.firstOrNull()
                            if (plane != null && image.width > 0 && image.height > 0) {
                                val buffer = plane.buffer.duplicate()
                                val renderZebra = zebraOverlayEnabledState.value
                                val renderFocusPeaking = focusPeakingEnabled.value
                                val sampleStep = CameraAnalysisPolicy.previewLumaSampleStep(
                                    image.width,
                                    image.height,
                                    renderZebra || renderFocusPeaking,
                                    analysisThermalStatus
                                )
                                val edges: MutableList<Offset> =
                                    if (renderFocusPeaking) ArrayList(250) else mutableListOf()
                                val overexposed: MutableList<Offset> =
                                    if (renderZebra) ArrayList(250) else mutableListOf()
                                val rowStride = plane.rowStride
                                val pixelStride = plane.pixelStride
                                var luminanceSum = 0L
                                var sampleCount = 0
                                var y = sampleStep / 2
                                while (y < image.height - 1) {
                                    var x = sampleStep / 2
                                    while (x < image.width - 1) {
                                        val index = y * rowStride + x * pixelStride
                                        if (index in 0 until buffer.limit()) {
                                            val value = buffer.get(index).toInt() and 0xFF
                                            luminanceSum += value
                                            sampleCount++

                                            if (renderZebra && value >= 242 &&
                                                ((x + y) / 8) % 2 == 0 && overexposed.size < 700
                                            ) {
                                                val px = x.toFloat() / image.width
                                                val py = y.toFloat() / image.height
                                                val oriented = when (image.imageInfo.rotationDegrees) {
                                                    90 -> Offset(1f - py, px)
                                                    180 -> Offset(1f - px, 1f - py)
                                                    270 -> Offset(py, 1f - px)
                                                    else -> Offset(px, py)
                                                }
                                                overexposed.add(
                                                    if (front) Offset(1f - oriented.x, oriented.y) else oriented
                                                )
                                            }

                                            if (renderFocusPeaking && x > 1 && y > 1 &&
                                                edges.size < 1_400
                                            ) {
                                                val leftIndex = index - pixelStride
                                                val upIndex = index - rowStride
                                                if (leftIndex >= 0 && upIndex >= 0 &&
                                                    upIndex < buffer.limit()
                                                ) {
                                                    val left = buffer.get(leftIndex).toInt() and 0xFF
                                                    val up = buffer.get(upIndex).toInt() and 0xFF
                                                    if (kotlin.math.abs(value - left) +
                                                        kotlin.math.abs(value - up) > 30
                                                    ) {
                                                        val px = x.toFloat() / image.width
                                                        val py = y.toFloat() / image.height
                                                        val oriented = when (image.imageInfo.rotationDegrees) {
                                                            90 -> Offset(1f - py, px)
                                                            180 -> Offset(1f - px, 1f - py)
                                                            270 -> Offset(py, 1f - px)
                                                            else -> Offset(px, py)
                                                        }
                                                        edges.add(
                                                            if (front) Offset(1f - oriented.x, oriented.y) else oriented
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        x += sampleStep
                                    }
                                    y += sampleStep
                                }

                                val normalizedLuma = if (sampleCount > 0) {
                                    (luminanceSum.toFloat() / sampleCount / 255f).coerceIn(0f, 1f)
                                } else 1f
                                mainExecutor.execute {
                                    if (renderFocusPeaking) peakPoints = edges
                                    else if (peakPoints.isNotEmpty()) peakPoints = emptyList()
                                    if (renderZebra) zebraPoints = overexposed
                                    else if (zebraPoints.isNotEmpty()) zebraPoints = emptyList()

                                    if (kotlin.math.abs(lowLightMeanLumaState.floatValue - normalizedLuma) >= 0.004f) {
                                        lowLightMeanLumaState.floatValue = normalizedLuma
                                    }
                                    val lowLightTransition = updateLowLightAfTransition(
                                        normalizedLuma = normalizedLuma,
                                        active = lowLightDetected,
                                        candidateStartedAtMs = lowLightCandidateStartedAtMs,
                                        nowMs = SystemClock.elapsedRealtime()
                                    )
                                    lowLightCandidateStartedAtMs = lowLightTransition.candidateStartedAtMs
                                    if (lowLightTransition.changed) {
                                        lowLightDetected = lowLightTransition.active
                                        android.util.Log.i(
                                            "FUJI_AF",
                                            "Low-light luminance hysteresis active=${lowLightTransition.active} meanLuma=${(normalizedLuma * 255f).roundToInt()}"
                                        )
                                    }
                                }
                            }
                        }

                    } catch (analysisError: Exception) {
                        android.util.Log.w(
                            "FUJI_ANALYSIS",
                            "Skipping an invalid preview-analysis frame",
                            analysisError
                        )
                    } finally {
                        if (!imageReleasedByFaceDetector) image.close()
                    }
                }
                analysisFrameAnalyzer = analysisFrameHandler
                if (cameraScreenVisibleState.value && !isProcessingState.value) {
                    analysis.setAnalyzer(analysisExecutor, analysisFrameHandler)
                } else {
                    analysis.clearAnalyzer()
                }

                // Use the exact ratio used by the Compose preview container. Reading
                // PreviewView.width/height here can pick up the previous layout during rotation.
                val viewPort = ViewPort.Builder(ratio, graphTargetRotation)
                    .setScaleType(ViewPort.FILL_CENTER)
                    .build()
                val groupBuilder = UseCaseGroup.Builder()
                    .setViewPort(viewPort)
                    .addUseCase(preview)
                    .addUseCase(capture)
                if (livePhotoVideoCapture != null) {
                    groupBuilder.addUseCase(livePhotoVideoCapture)
                } else if (!nativeProcessingExtensionActive || nativeProcessingAnalysisSupported) {
                    groupBuilder.addUseCase(analysis)
                }
                val group = groupBuilder.build()
                val bound = provider.bindToLifecycle(lifecycleOwner, selector, group)
                android.util.Log.i(
                    "FUJI_CAMERA_REBIND",
                    "BOUND generation=$bindGeneration cameraId=${CameraKit.cameraIdOf(bound.cameraInfo) ?: "unknown"}"
                )
                camera = bound
                imageCapture = capture
                videoCaptureUseCase = livePhotoVideoCapture

                val actualCamera2Info = runCatching {
                    Camera2CameraInfo.from(bound.cameraInfo)
                }.getOrNull()
                val actualCameraId = CameraKit.cameraIdOf(bound.cameraInfo)
                activeCameraCharacteristics = actualCameraId?.let { id ->
                    CameraEnumerator.characteristics(context, id)
                }
                faceSensorToDisplayRotation = runCatching {
                    bound.cameraInfo.getSensorRotationDegrees(rotation)
                }.getOrDefault(0)
                val availableFaceModes = activeCameraCharacteristics?.get(
                    CameraCharacteristics.STATISTICS_INFO_AVAILABLE_FACE_DETECT_MODES
                ) ?: intArrayOf()
                val faceDetectMode = if (faceTrackingMode == "face") {
                    when {
                        availableFaceModes.contains(CaptureRequest.STATISTICS_FACE_DETECT_MODE_FULL) ->
                            CaptureRequest.STATISTICS_FACE_DETECT_MODE_FULL
                        availableFaceModes.contains(CaptureRequest.STATISTICS_FACE_DETECT_MODE_SIMPLE) ->
                            CaptureRequest.STATISTICS_FACE_DETECT_MODE_SIMPLE
                        else -> null
                    }
                } else null
                hardwareFaceDetectionAvailable = faceDetectMode != null
                if (faceTrackingEnabled) {
                    runCatching {
                        val faceOptions = CaptureRequestOptions.Builder()
                            .setCaptureRequestOption(
                                CaptureRequest.STATISTICS_FACE_DETECT_MODE,
                                faceDetectMode ?: CaptureRequest.STATISTICS_FACE_DETECT_MODE_OFF
                            )
                            .build()
                        Camera2CameraControl.from(bound.cameraControl).addCaptureRequestOptions(faceOptions)
                        if (faceDetectMode != null) {
                            android.util.Log.i(
                                "FUJI_FACE_TRACK",
                                "mode=face; camera2FaceMode=${if (faceDetectMode == CaptureRequest.STATISTICS_FACE_DETECT_MODE_FULL) "FULL" else "SIMPLE"}"
                            )
                        } else {
                            android.util.Log.i(
                                "FUJI_FACE_TRACK",
                                "mode=face_eye; Camera2 face stats OFF; ML Kit eye contours enabled at 640x480/24fps."
                            )
                        }
                    }.onFailure {
                        android.util.Log.w("FUJI_FACE_TRACK", "Could not configure Camera2 face detection", it)
                        hardwareFaceDetectionAvailable = false
                    }
                } else {
                    hardwareFaceDetectionAvailable = false
                    faceTrackCenterState.value = null
                    faceTrackSizeState.value = null
                    faceEyeCenterState.value = null
                    faceTrackSmoother.reset()
                }
                activeCameraDetails = discoveredCamera2.firstOrNull {
                    it.id == actualCameraId && it.parentId == null
                }
                activePhysicalCameraDetails = discoveredCamera2.filter {
                    it.parentId == actualCameraId
                }
                android.util.Log.i(
                    "FUJI_CAMERA2_ACTIVE",
                    "CameraX bound cameraId=${actualCameraId ?: "unknown"}, " +
                        "hardware=${activeCameraDetails?.hardwareLevel ?: "unknown"}, " +
                        "physicalIds=${activeCameraDetails?.physicalIds ?: emptySet<String>()}"
                )
                boundCameraRotation = rotation
                boundCameraLandscape = DeviceRotationPolicy.isLandscapeCaptureRotation(rotation)
                evIndex = appPrefs.getInt("pro_ev_index", 0)
                val zoomStateOnBind = bound.cameraInfo.zoomState.value
                val savedZoom = if (xHalfModeEnabled) XHalfModePolicy.lockedZoomRatio()
                    else appPrefs.getFloat("camera_zoom_ratio", 1f)
                val cameraXZoomMaximum = zoomStateOnBind?.maxZoomRatio ?: 1f
                val zoomAssessment = Camera2Info.opticalZoomAssessment(activeCameraDetails, activePhysicalCameraDetails, camera2Inventory)
                val cameraReportedZoomMaximum = Camera2Info.cameraReportedZoomMax(activeCameraDetails, cameraXZoomMaximum)
                val maxSelectableZoom = Camera2Info.maxSelectableZoom(
                    activeCameraDetails,
                    activePhysicalCameraDetails,
                    cameraXZoomMaximum,
                    camera2Inventory
                )
                val maxTotalZoom = maxTotalSelectableZoom(cameraReportedZoomMaximum, zoomAssessment)
                val lensEquivalentSummary = buildList {
                    activeCameraDetails?.eq35Mm?.let { add("logical=" + String.format(Locale.US, "%.1f", it)) }
                    activePhysicalCameraDetails.forEach { lens ->
                        lens.eq35Mm?.let { add(lens.id + "=" + String.format(Locale.US, "%.1f", it)) }
                    }
                }.joinToString()
                android.util.Log.i(
                    "FUJI_ZOOM_CAPABILITY",
                    "cameraId=" + actualCameraId + " lenses35mm=[" + lensEquivalentSummary + "] main35mm=" +
                        zoomAssessment.mainEquivalent35Mm + " longest35mm=" + zoomAssessment.longestEquivalent35Mm +
                        " opticalTele=" + zoomAssessment.hasOpticalTelephoto + " opticalRatio=" + zoomAssessment.opticalRatio +
                        " CONTROL_ZOOM_RATIO_RANGE=" + activeCameraDetails?.controlZoomRatioMin + ".." + activeCameraDetails?.controlZoomRatioMax +
                        " cameraXMax=" + cameraXZoomMaximum + " reportedMax=" + cameraReportedZoomMaximum +
                        " cameraControlMax=" + maxSelectableZoom + " totalMax=" + maxTotalZoom +
                        " digitalZoomAvailable=" + (maxTotalZoom > maxSelectableZoom) +
                        " min=" + (zoomStateOnBind?.minZoomRatio ?: 1f)
                )
                val restoredPlan = resolveZoomExecutionPlan(
                    requestedZoomRatio = savedZoom,
                    minimumCameraRatio = zoomStateOnBind?.minZoomRatio ?: 1f,
                    cameraReportedMaximum = cameraReportedZoomMaximum,
                    assessment = zoomAssessment
                )
                val restoredLensRoute = resolveIndependentZoomCameraRoute(
                    requestedTotalZoomRatio = savedZoom,
                    defaultCameraId = zoomDefaultCameraId,
                    mainEquivalent35Mm = zoomAssessment.mainEquivalent35Mm,
                    availableLenses = zoomCameraLensOptions,
                    activeCameraId = actualCameraId
                )?.takeIf { it.cameraId == actualCameraId }
                val restoredControlRatio = restoredLensRoute?.cameraControlZoomRatio
                    ?: restoredPlan.cameraControlZoomRatio
                val restoredCropRatio = restoredLensRoute?.digitalCropRatio
                    ?: restoredPlan.digitalCropRatio
                val restoredZoom = if (xHalfModeEnabled) XHalfModePolicy.lockedZoomRatio()
                    else restoredLensRoute?.effectiveTotalZoomRatio ?: restoredPlan.effectiveZoomRatio
                zoomSel = restoredZoom
                zoomBarDrawRatio.floatValue = restoredZoom
                actualZoomRatio = restoredZoom
                digitalZoomCropScale = restoredCropRatio
                zoomFromCaptureResult = Float.NaN
                zoomRestoreExpectedCameraRatio = restoredControlRatio
                android.util.Log.i(
                    "FUJI_ZOOM_LENS_ROUTE",
                    "BOUND cameraId=${actualCameraId ?: "unknown"} default=${zoomDefaultCameraId ?: "unknown"} routed=${restoredLensRoute != null} " +
                        "total=$restoredZoom cameraRatio=$restoredControlRatio crop=$restoredCropRatio"
                )
                zoomRestoreBindGeneration = bindGeneration
                zoomRestoreInteractionGeneration = zoomInteractionGeneration[0]
                zoomRestorePending = true
                runCatching {
                    applyCameraZoomRatio(
                        camera = bound,
                        requestedRatio = restoredControlRatio,
                        cameraXMinimum = zoomStateOnBind?.minZoomRatio ?: 1f,
                        cameraXMaximum = zoomStateOnBind?.maxZoomRatio ?: 1f,
                        camera2Minimum = activeCameraDetails?.controlZoomRatioMin,
                        camera2Maximum = activeCameraDetails?.controlZoomRatioMax
                    )
                }
                val capabilities = runCatching {
                    Camera2CameraInfo.from(bound.cameraInfo).getCameraCharacteristic(
                        CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES
                    )
                }.getOrNull()
                val supportsManualSensor = capabilities?.contains(
                    CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR
                ) == true
                // Film profile uses AE/AWB auto without overwriting X Half's persisted
                // manual values. Returning to X Half restores the previous sensor profile.
                if (xHalfFilmModeEnabled) {
                    runCatching {
                        applyCameraExposureState(
                            bound, false, false, manualIso, manualShutterNs, manualIso, manualShutterNs
                        )
                    }.onFailure {
                        android.util.Log.w("FUJI_XHALF_FILM", "Could not restore automatic exposure", it)
                    }
                    runCatching { applyAutoWhiteBalance(bound) }
                } else {
                    if (supportsManualSensor) {
                        runCatching {
                            applyCameraExposureState(
                                bound, manualIsoEnabled, manualShutterEnabled,
                                manualIso, manualShutterNs, manualIso, manualShutterNs
                            )
                        }.onFailure {
                            android.util.Log.w("FUJI_EXPOSURE", "Could not restore sensor exposure", it)
                        }
                    } else {
                        android.util.Log.i("FUJI_EXPOSURE", "Manual sensor exposure unavailable; leaving AE automatic")
                    }
                    if (manualColorTempEnabled) applyManualWhiteBalance(bound, manualColorTemp)
                    else applyAutoWhiteBalance(bound)
                }
                val focusModes = runCatching {
                    Camera2CameraInfo.from(bound.cameraInfo)
                        .getCameraCharacteristic(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES)
                }.getOrNull()
                val focusDistance = activeCameraDetails?.minFocusDiopter ?: 0f
                if (focusDistance > 0f && focusModes?.contains(CameraCharacteristics.CONTROL_AF_MODE_OFF) == true) {
                    when {
                        milkyWayInfinityFocusEnabled -> runCatching { applyManualFocus(bound, 0f) }
                        manualFocus > 0f -> runCatching {
                            applyManualFocus(bound, manualFocus.coerceIn(0f, focusDistance))
                        }
                    }
                }
            }

            // Always capture ordinary JPEG; no Ultra HDR/JPEG_R path.
            val preferJpegR = false
            preserveUltraHdrOutput = false
            try {
                val requestedFormat = when {
                    rawCaptureActive -> rawCaptureFormat
                    preferJpegR -> ImageCapture.OUTPUT_FORMAT_JPEG_ULTRA_HDR
                    else -> ImageCapture.OUTPUT_FORMAT_JPEG
                }
                var actualCaptureFormat = requestedFormat
                try {
                    bindCapture(requestedFormat)
                    if (!preferJpegR && hdrCaptureRequested && !hdrExtensionActive) {
                        softwareHdrFallback = true
                        localizedToast(
                            context,
                            "Đang dùng Software HDR bằng CPU vì thiết bị không cung cấp HDR Extension.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                } catch (formatError: Exception) {
                    if (hdrExtensionActive && preferJpegR) {
                        android.util.Log.w("FUJI_HDR", "HDR extension does not accept JPEG_R; retrying as JPEG", formatError)
                        provider.unbindAll()
                        actualCaptureFormat = ImageCapture.OUTPUT_FORMAT_JPEG
                        bindCapture(actualCaptureFormat)
                    } else throw formatError
                }

                if (preferJpegR) {
                    val jpegRSupported = actualCaptureFormat == ImageCapture.OUTPUT_FORMAT_JPEG_ULTRA_HDR &&
                        runCatching {
                            ImageCapture.getImageCaptureCapabilities(camera!!.cameraInfo)
                                .supportedOutputFormats
                                .contains(ImageCapture.OUTPUT_FORMAT_JPEG_ULTRA_HDR)
                        }.getOrDefault(false)
                    if (jpegRSupported) {
                        preserveUltraHdrOutput = true
                    }
                    if (!jpegRSupported && !hdrExtensionActive) {
                        preserveUltraHdrOutput = false
                        ultraHdr = false
                        softwareHdrFallback = hdrCaptureRequested
                        localizedToast(
                            context,
                            if (hdrCaptureRequested) "Thiết bị không có HDR phần cứng; sẽ dùng Software HDR bằng CPU sau khi chụp."
                            else "Camera không hỗ trợ Ultra HDR; đã chuyển về JPEG thường.",
                            Toast.LENGTH_LONG
                        ).show()
                        provider.unbindAll()
                        bindCapture(ImageCapture.OUTPUT_FORMAT_JPEG)
                    } else if (!jpegRSupported && hdrExtensionActive) {
                        preserveUltraHdrOutput = false
                        localizedToast(context,
                            "HDR đa khung đang hoạt động; máy không hỗ trợ JPEG_R nên ảnh được lưu dạng JPEG.",
                            Toast.LENGTH_LONG).show()
                        provider.unbindAll()
                        bindCapture(ImageCapture.OUTPUT_FORMAT_JPEG)
                    }
                }
            } catch (e: Exception) {
                if (nativeProcessingExtensionActive) {
                    android.util.Log.w(
                        "FUJI_NATIVE_IMAGE",
                        "OEM extension bind failed; retrying with the device's default ISP pipeline",
                        e
                    )
                    nativeProcessingExtensionActive = false
                    selector = baseSelector
                    provider.unbindAll()
                    val fallbackBound = runCatching { bindCapture(ImageCapture.OUTPUT_FORMAT_JPEG) }
                    if (fallbackBound.isSuccess && camera != null && imageCapture != null) {
                        localizedToast(
                            context,
                            "Camera OEM Extension không khởi chạy được; đang dùng pipeline ISP mặc định của thiết bị.",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        camera = null
                        imageCapture = null
                        localizedToast(
                            context,
                            "Không thể khởi tạo camera theo pipeline gốc của thiết bị.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                } else if (hdrExtensionActive) {
                    // Some FULL/LEVEL_3 implementations still reject the three-use-case
                    // combination. Drop only the OEM extension and retry the base camera.
                    android.util.Log.w("FUJI_HDR", "HDR extension bind failed; retrying base camera", e)
                    hdrExtensionActive = false
                    selector = baseSelector
                    provider.unbindAll()
                    var fallbackFormat = if (preferJpegR) ImageCapture.OUTPUT_FORMAT_JPEG_ULTRA_HDR
                        else ImageCapture.OUTPUT_FORMAT_JPEG
                    var fallbackBound = runCatching { bindCapture(fallbackFormat) }
                    if (fallbackBound.isFailure && fallbackFormat == ImageCapture.OUTPUT_FORMAT_JPEG_ULTRA_HDR) {
                        provider.unbindAll()
                        fallbackFormat = ImageCapture.OUTPUT_FORMAT_JPEG
                        fallbackBound = runCatching { bindCapture(fallbackFormat) }
                    }
                    if (fallbackBound.isSuccess && camera != null && imageCapture != null) {
                        val fallbackJpegRSupported =
                            fallbackFormat == ImageCapture.OUTPUT_FORMAT_JPEG_ULTRA_HDR &&
                                runCatching {
                                    ImageCapture.getImageCaptureCapabilities(camera!!.cameraInfo)
                                        .supportedOutputFormats
                                        .contains(ImageCapture.OUTPUT_FORMAT_JPEG_ULTRA_HDR)
                                }.getOrDefault(false)
                        preserveUltraHdrOutput = fallbackJpegRSupported
                        if (hdrCaptureRequested && !fallbackJpegRSupported) {
                            softwareHdrFallback = true
                            localizedToast(
                                context,
                                "HDR Extension không ghép được với camera này; đang chuyển sang Software HDR xử lý bằng CPU.",
                                Toast.LENGTH_LONG
                            ).show()
                        } else if (hdrCaptureRequested) {
                            localizedToast(
                                context,
                                "HDR Extension không thể ghép với luồng live; đang dùng Ultra HDR JPEG_R thay thế.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    } else {
                        camera = null
                        imageCapture = null
                        preserveUltraHdrOutput = false
                        localizedToast(
                            context,
                            "Không thể khởi tạo HDR hoặc camera: ${e.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                } else if (livePhotoEnabled) {
                    android.util.Log.w(
                        "FUJI_LIVE_PHOTO",
                        "48MP still + video combination failed; retrying Live Photo at 12.5MP",
                        e
                    )
                    provider.unbindAll()
                    val livePhotoRetry = runCatching {
                        bindCapture(ImageCapture.OUTPUT_FORMAT_JPEG, 12_500_000L)
                    }
                    if (livePhotoRetry.isSuccess && camera != null &&
                        imageCapture != null && videoCaptureUseCase != null
                    ) {
                        localizedToast(
                            context,
                            "Live Photo dùng 12.5MP trên tổ hợp camera hiện tại để giữ được clip chuyển động.",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        provider.unbindAll()
                        livePhotoEnabled = false
                        appPrefs.edit().putBoolean("live_photo_enabled", false).apply()
                        videoCaptureUseCase = null
                        val normalRetry = runCatching {
                            bindCapture(ImageCapture.OUTPUT_FORMAT_JPEG, 12_500_000L)
                        }
                        if (normalRetry.isFailure) {
                            camera = null
                            imageCapture = null
                            videoCaptureUseCase = null
                        }
                        localizedToast(
                            context,
                            "Camera này không hỗ trợ Live Photo đồng thời với ảnh tĩnh; đã tắt Live Photo và khôi phục chế độ chụp thường.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                } else if (ultraHdr || hdrCaptureRequested) {
                    preserveUltraHdrOutput = false
                    ultraHdr = false
                    softwareHdrFallback = hdrCaptureRequested
                    if (hdrCaptureRequested) {
                        localizedToast(
                            context,
                            "Camera không hỗ trợ HDR phần cứng; đang dùng Software HDR bằng CPU.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                    provider.unbindAll()
                    runCatching { bindCapture(ImageCapture.OUTPUT_FORMAT_JPEG) }
                        .onFailure {
                            camera = null
                            imageCapture = null
                            localizedToast(context, "Không thể khởi tạo HDR hoặc camera: ${it.message}", Toast.LENGTH_LONG).show()
                        }
                } else {
                    camera = null
                    imageCapture = null
                    localizedToast(context, "Không mở được camera: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
            captureSetupReady = camera != null && imageCapture != null &&
                (!livePhotoEnabled || videoCaptureUseCase != null)
                } catch (cameraInitError: Exception) {
                    android.util.Log.e(
                        "FUJI_STARTUP",
                        "CameraX startup callback failed; keeping FujiFilm Mode open",
                        cameraInitError
                    )
                    runCatching { provider.unbindAll() }
                    camera = null
                    imageCapture = null
                    videoCaptureUseCase = null
                    previewUseCase = null
                    analysisUseCase = null
                    captureSetupReady = false
                    runCatching {
                        localizedToast(
                            context,
                            "Không thể khởi tạo camera. Giao diện vẫn được giữ mở: ${cameraInitError.message ?: "lỗi thiết bị"}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }, mainExecutor)
            } catch (providerInitError: Exception) {
                android.util.Log.e(
                    "FUJI_STARTUP",
                    "CameraX provider initialization failed; keeping FujiFilm Mode open",
                    providerInitError
                )
                camera = null
                imageCapture = null
                captureSetupReady = false
                runCatching {
                    localizedToast(
                        context,
                        "Không thể khởi tạo dịch vụ camera: ${providerInitError.message ?: "lỗi thiết bị"}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }, mainExecutor)
    }

    LaunchedEffect(camera, imageCapture, front, illuminationMode) {
        val activeCamera = camera ?: return@LaunchedEffect
        val hasLed = !front && activeCamera.cameraInfo.hasFlashUnit()
        if (illuminationMode != "off" && !hasLed) {
            illuminationMode = "off"
            appPrefs.edit()
                .putString("camera_illumination_mode", "off")
                .putInt("camera_flash_mode", ImageCapture.FLASH_MODE_OFF)
                .apply()
            localizedToast(context, "Camera này không có đèn LED/flash phía sau.", Toast.LENGTH_LONG).show()
            return@LaunchedEffect
        }
        runCatching {
            activeCamera.cameraControl.enableTorch(illuminationMode == "continuous" && hasLed)
            imageCapture?.flashMode = if (illuminationMode == "pulse" && hasLed) {
                ImageCapture.FLASH_MODE_ON
            } else {
                ImageCapture.FLASH_MODE_OFF
            }
        }.onFailure {
            android.util.Log.w("FUJI_FLASH", "Could not apply illumination mode=$illuminationMode", it)
            if (illuminationMode != "off") {
                illuminationMode = "off"
                appPrefs.edit()
                    .putString("camera_illumination_mode", "off")
                    .putInt("camera_flash_mode", ImageCapture.FLASH_MODE_OFF)
                    .apply()
                localizedToast(context, "Không thể bật chế độ đèn đã chọn trên camera này.", Toast.LENGTH_LONG).show()
            }
        }
    }
    DisposableEffect(camera) {
        val activeCamera = camera
        onDispose {
            runCatching { activeCamera?.cameraControl?.enableTorch(false) }
        }
    }
    LaunchedEffect(targetRotation, imageCapture, previewUseCase, analysisUseCase, videoCaptureUseCase) {
        // Preview, analysis, video HUD and ViewPort stay in the app's fixed landscape
        // coordinate system. Only the still image's target rotation follows the grip.
        imageCapture?.targetRotation = targetRotation
        previewUseCase?.targetRotation = initialDeviceRotation
        analysisUseCase?.targetRotation = initialDeviceRotation
        videoCaptureUseCase?.targetRotation = initialDeviceRotation

        // The graph crop is fixed for X Half; there is no rotation-triggered rebind.
        // The still-capture target has now been updated, so the shutter may use it.
        boundCameraRotation = targetRotation
        boundCameraLandscape = DeviceRotationPolicy.isLandscapeCaptureRotation(targetRotation)
        CrashContextDiagnostics.recordUiEvent("CAMERAX_TARGET_ROTATION preview=landscape capture=$targetRotation")
        android.util.Log.i(
            "FUJI_ORIENTATION",
            "CAMERAX_TARGET_ROTATION preview=$initialDeviceRotation capture=$targetRotation " +
                "xHalf=$xHalfModeEnabled bindGeneration=$cameraBindGeneration"
        )
    }

    // Restore the latest app-owned photo after relaunch, then refresh its thumbnail.
    LaunchedEffect(Unit) {
        if (lastUri == null) {
            val recent = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.query(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        arrayOf(MediaStore.Images.Media._ID),
                        "${MediaStore.Images.Media.RELATIVE_PATH} LIKE ? AND ${MediaStore.Images.Media.MIME_TYPE} = ?",
                        arrayOf("Pictures/FujifilmMode/%", "image/jpeg"),
                        "${MediaStore.Images.Media.DATE_ADDED} DESC"
                    )?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            ContentUris.withAppendedId(
                                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                                cursor.getLong(0)
                            )
                        } else null
                    }
                }.getOrNull()
            }
            if (recent != null) lastUri = recent
        }
    }

    LaunchedEffect(lastUri, thumbnailRequestKey) {
        val uri = lastUri
        val shutterTimestamp = captureTimestampForThumbnail
        val shutterStartedRealtime = captureStartedRealtimeForThumbnail
        val aeLockAtCapture = aeLockedAtCapture
        val afLockAtCapture = afLockedAtCapture
        if (uri == null) {
            thumb = null
            return@LaunchedEffect
        }
        val thumbnailStartedAt = SystemClock.elapsedRealtime()
        thumb = withContext(Dispatchers.IO) {
            runCatching {
                FastCameraThumbnail.decode(context, uri, maxSide = 320)?.asImageBitmap()
                    ?: error("Sampled JPEG thumbnail decode returned no bitmap")
            }.onFailure {
                android.util.Log.e("FUJI_GALLERY", "ALBUM_THUMB_LOAD id=${uri.lastPathSegment} result=fail", it)
                CrashContextDiagnostics.recordUiEvent("ALBUM_THUMB_LOAD id=${uri.lastPathSegment} fail")
            }.getOrNull()?.also {
                val decodeDurationMs = (SystemClock.elapsedRealtime() - thumbnailStartedAt).coerceAtLeast(0L)
                android.util.Log.i(
                    "FUJI_GALLERY",
                    "ALBUM_THUMB_LOAD id=${uri.lastPathSegment} result=ok decodeMs=$decodeDurationMs"
                )
                CrashContextDiagnostics.recordUiEvent("ALBUM_THUMB_LOAD id=${uri.lastPathSegment} ok decodeMs=$decodeDurationMs")
                // lastUri is refreshed immediately after capture and after rendering.
                // Only the first successful preview represents shutter-to-thumbnail latency.
                if (shutterTimestamp > 0L && shutterStartedRealtime > 0L &&
                    thumbnailLatencyRecordedForCapture != shutterTimestamp
                ) {
                    thumbnailLatencyRecordedForCapture = shutterTimestamp
                    val latencyMs = (SystemClock.elapsedRealtime() - shutterStartedRealtime).coerceAtLeast(0L)
                    CaptureDiagnostics.updateCaptureMetrics(
                        context = context,
                        timestamp = shutterTimestamp,
                        captureToThumbnailMs = latencyMs,
                        aeLocked = aeLockAtCapture,
                        afLocked = afLockAtCapture
                    )
                    val withinThumbnailBudget = latencyMs <= Tuning.CAMERA_THUMBNAIL_TARGET_MS
                    val latencyEvent = "CAPTURE_TO_THUMBNAIL timestamp=$shutterTimestamp durationMs=$latencyMs " +
                        "decodeMs=$decodeDurationMs targetMs=${Tuning.CAMERA_THUMBNAIL_TARGET_MS} result=${if (withinThumbnailBudget) "PASS" else "OVER_BUDGET"}"
                    if (withinThumbnailBudget) {
                        android.util.Log.i("FUJI_CAPTURE_LATENCY", latencyEvent)
                    } else {
                        android.util.Log.w("FUJI_CAPTURE_LATENCY", latencyEvent)
                        CaptureDiagnostics.recordWarning(
                            context,
                            "Thumbnail mất ${latencyMs}ms, vượt mục tiêu ${Tuning.CAMERA_THUMBNAIL_TARGET_MS}ms."
                        )
                    }
                    CrashContextDiagnostics.recordUiEvent(latencyEvent)
                }
            }
        }
    }

    fun startStarTrailSession(activeCapture: ImageCapture, activeCamera: Camera) {
        val captureTimestampMillis = System.currentTimeMillis()
        captureTimestampForThumbnail = captureTimestampMillis
        captureStartedRealtimeForThumbnail = SystemClock.elapsedRealtime()
        hudRecompositionsAtCapture = UiRecompositionCounters.hudCompositionCount()
        zoomRecompositionsAtCapture = UiRecompositionCounters.zoomCompositionCount()
        droppedFrameReportsAtCapture = CameraFrameMetricsDiagnostics.totalDroppedCallbackReportCount()
        val captureRotation = targetRotation
        val captureIsLandscape = DeviceRotationPolicy.isLandscapeCaptureRotation(captureRotation)
        if (boundCameraRotation != captureRotation ||
            boundCameraLandscape != captureIsLandscape
        ) {
            targetRotation = captureRotation
            localizedToast(
                context,
                "Đang đồng bộ hướng và tỉ lệ khung ngắm, hãy chụp lại sau một chút.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        localView.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        activeCapture.targetRotation = captureRotation
        previewUseCase?.targetRotation = initialDeviceRotation
        analysisUseCase?.targetRotation = initialDeviceRotation
        if (appPrefs.getBoolean("shutter_sound_enabled", true)) {
            playConfiguredShutterSound(context)
        }

        val info = runCatching { Camera2CameraInfo.from(activeCamera.cameraInfo) }.getOrNull()
        val capabilities = info?.getCameraCharacteristic(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)
        val exposureRange = info?.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE)
        val sensitivityRange = info?.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)
        val maxFrameDuration = info?.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_MAX_FRAME_DURATION)
            ?: Long.MAX_VALUE
        val manualSensorSupported = capabilities?.contains(
            CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR
        ) == true && exposureRange != null && sensitivityRange != null
        val effectiveExposureNs = if (manualSensorSupported) {
            val safeUpper = minOf(exposureRange!!.upper, maxFrameDuration)
                .coerceAtLeast(exposureRange.lower)
            (starTrailExposureSeconds.toLong() * 1_000_000_000L)
                .coerceIn(exposureRange.lower, safeUpper)
        } else 0L
        val effectiveIso = if (manualSensorSupported) 800.coerceIn(
            sensitivityRange!!.lower, sensitivityRange.upper
        ) else 0
        val appliedExposureLabel = if (manualSensorSupported) {
            "%.1fs · ISO %d · focus ∞".format(
                Locale.US, effectiveExposureNs / 1_000_000_000.0, effectiveIso
            )
        } else {
            "AE tự động · không hỗ trợ manual sensor"
        }
        starTrailExposureStatus = appliedExposureLabel
        activeCapture.flashMode = ImageCapture.FLASH_MODE_OFF

        starTrailStopRequested = false
        starTrailFrameCount = 0
        starTrailStartedAtMillis = System.currentTimeMillis()
        starTrailElapsedSeconds = 0
        starTrailCaptureInProgress = true
        starTrailTimerJob?.cancel()
        starTrailTimerJob = scope.launch {
            while (starTrailCaptureInProgress) {
                starTrailElapsedSeconds =
                    ((System.currentTimeMillis() - starTrailStartedAtMillis) / 1000L).toInt()
                delay(1000)
            }
        }
        localizedToast(
            context,
            if (manualSensorSupported) {
                "Star Trails đang ghi: $appliedExposureLabel. Nhấn nút chụp lần nữa để dừng và ghép vệt sao."
            } else {
                "Camera không hỗ trợ phơi sáng thủ công; Star Trails dùng AE tự động. Nhấn lần nữa để dừng và ghép."
            },
            Toast.LENGTH_LONG
        ).show()

        val sessionId = System.currentTimeMillis().toString()
        val focal = info?.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
            ?.firstOrNull()?.let { "%.1f mm".format(Locale.US, it) } ?: ""
        val aperture = info?.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES)
            ?.firstOrNull()?.let { "f/%.1f".format(Locale.US, it) } ?: ""

        scope.launch {
            val frames = mutableListOf<File>()
            var outputUri: Uri? = null
            var stoppedForStorage = false
            var stoppedForBattery = false
            try {
                while (!starTrailStopRequested) {
                    if (!batteryCharging && batteryPercent in 0..5) {
                        stoppedForBattery = true
                        break
                    }
                    // Keep recording until the second shutter press. Stop early only to protect
                    // the device from filling its cache partition during a very long session.
                    if (context.cacheDir.usableSpace < 256L * 1024L * 1024L) {
                        stoppedForStorage = true
                        break
                    }
                    val frameFile = File(
                        context.cacheDir,
                        "fuji-star-" + sessionId + "-" + frames.size + ".jpg"
                    )
                    val captureResult = withContext(Dispatchers.IO) {
                        NightShotProcessor.captureFrameToFileAndPersist(
                            activeCapture,
                            frameFile
                        )
                    }
                    if (!captureResult.success) {
                        runCatching { frameFile.delete() }
                        val reason = captureResult.failureReason ?: "Unknown CameraX frame capture failure"
                        val graphClosed = reason.contains("closed", ignoreCase = true) &&
                            (reason.contains("graph", ignoreCase = true) ||
                                reason.contains("session", ignoreCase = true))
                        android.util.Log.e(
                            "FUJI_STAR_TRAILS",
                            "FRAME_CAPTURE_FAILED retainedFrames=${frames.size} graphClosed=$graphClosed reason=$reason"
                        )
                        CrashContextDiagnostics.recordUiEvent(
                            "STAR_TRAILS_FRAME_FAILED retained=${frames.size} graphClosed=$graphClosed reason=$reason"
                        )
                        if (graphClosed && frames.size < 2 && !cameraGraphRecoveryRetryUsed && cameraScreenVisible) {
                            cameraGraphRecoveryRetryUsed = true
                            cameraGraphRecoveryRetryPending = true
                            cameraGraphRecoveryRetrySignature =
                                "$mode|$lunaNovaMode|$nightShotMode|$rawCaptureMode"
                            cameraGraphRecoveryStartGeneration = cameraBindGeneration
                            captureSetupReady = false
                            previewLiveFrameValidated = false
                            deepCameraRebindToken++
                            CrashContextDiagnostics.recordUiEvent(
                                "STAR_TRAILS_CLOSED_GRAPH_REBIND_REQUESTED generation=$cameraBindGeneration"
                            )
                        }
                        break
                    }
                    frames.add(frameFile)
                    starTrailFrameCount = frames.size
                    starTrailElapsedSeconds =
                        ((System.currentTimeMillis() - starTrailStartedAtMillis) / 1000L).toInt()
                    delay(120)
                }
                starTrailCaptureInProgress = false
                if (stoppedForStorage) {
                    localizedToast(
                        context,
                        "Star Trails tự dừng để bảo vệ bộ nhớ tạm. Đang ghép các khung đã ghi.",
                        Toast.LENGTH_LONG
                    ).show()
                }

                if (stoppedForBattery) {
                    android.util.Log.w(
                        "FUJI_NIGHTSHOT",
                        "Star Trails stopped at critical battery; retainedFrames=" + frames.size
                    )
                }
                if (frames.size >= 2) {
                    isProcessing = true
                    processingProgress = 10
                    processingEtaSeconds = -1
                    processingLabel = "Đang ghép vệt sao · ${frames.size} khung hình"
                    val starUri = withContext(Dispatchers.IO) {
                        NightShotProcessor.saveStarTrails(context, frames) { mergeProgress ->
                            mainExecutor.execute {
                                processingLabel = "Đang ghép vệt sao · ${frames.size} khung hình"
                                processingProgress = (10 + mergeProgress * 0.75f)
                                    .toInt().coerceIn(10, 84)
                            }
                        }
                    }
                    if (starUri != null) {
                        outputUri = starUri
                        withContext(Dispatchers.Main) {
                            processingProgress = 86
                            processingLabel = "Đang hoàn tất ảnh Star Trails"
                        }
                        val postProcessed = withContext(Dispatchers.IO) {
                            val unfilteredPreview = runCatching {
                                decodeUprightBitmap(context, starUri, maxDimension = 640)
                            }.getOrNull()
                            if (unfilteredPreview != null) {
                                withContext(Dispatchers.Main) { filterPreviewSourceBitmap = unfilteredPreview }
                            }
                            val exportStageDurations = linkedMapOf<String, Long>()
                            val watermarkWasRequested = WatermarkPreferences.isEnabled(appPrefs)
                            val watermarkStartedAtMs = SystemClock.elapsedRealtime()
                            val stamped = runCatching {
                                WatermarkFinalizer.ensure(
                                    context,
                                    starUri,
                                    focal,
                                    aperture,
                                    if (manualSensorSupported) "%.1fs".format(
                                        Locale.US, effectiveExposureNs / 1_000_000_000.0
                                    ) else "AUTO",
                                    if (manualSensorSupported) effectiveIso.toString() else "AUTO",
                                                                        onStageDuration = { stage, duration ->
                                        exportStageDurations[stage] = duration
                                    },
                                    captureTimestampMillis = captureTimestampMillis
                                )
                            }.onFailure {
                                android.util.Log.e("FUJI_STAR_TRAILS", "Final filter/watermark export failed", it)
                            }.getOrDefault(false)
                            val watermarkDurationMs = SystemClock.elapsedRealtime() - watermarkStartedAtMs
                            val metadata = runCatching {
                                finalizeCapturedImageMetadata(context, starUri)
                            }.onFailure {
                                android.util.Log.w("FUJI_STAR_TRAILS", "Metadata finalization failed", it)
                            }.getOrDefault(false)
                            val dimensions = CaptureDiagnostics.readImageDimensions(context, starUri)
                            val runtime = Runtime.getRuntime()
                            val sampledHeapBytes = (runtime.totalMemory() - runtime.freeMemory()).coerceAtLeast(0L)
                            CaptureDiagnostics.record(
                                context,
                                CaptureDiagnosticEntry(
                                    timestamp = captureTimestampMillis,
                                    mode = "Star Trails",
                                    filter = appPrefs.getString("selected_filter", "Không") ?: "Không",
                                    watermarkEnabled = watermarkWasRequested,
                                    watermarkPrinted = watermarkWasRequested && stamped,
                                    outputWidth = dimensions.first,
                                    outputHeight = dimensions.second,
                                    stageTimesMs = mapOf(
                                        "Chụp" to -1L,
                                        "Ghép" to -1L,
                                        "Nâng" to -1L,
                                        "Bộ lọc" to (exportStageDurations["Bộ lọc"] ?: -1L),
                                        "Watermark" to (exportStageDurations["Watermark"] ?: watermarkDurationMs),
                                        "Mã hóa" to (exportStageDurations["Mã hóa"] ?: -1L),
                                        "Ghi file" to (exportStageDurations["Ghi file"] ?: -1L)
                                    ),
                                    peakMemoryBytes = sampledHeapBytes,
                                    hudRecompositions = (UiRecompositionCounters.hudCompositionCount() - hudRecompositionsAtCapture).coerceAtLeast(0L),
zoomRecompositions = (UiRecompositionCounters.zoomCompositionCount() - zoomRecompositionsAtCapture).coerceAtLeast(0L),
droppedFrameReports = (CameraFrameMetricsDiagnostics.totalDroppedCallbackReportCount() - droppedFrameReportsAtCapture).coerceAtLeast(0L)
                                )
                            )
                            listOf(stamped, metadata)
                        }
                        withContext(Dispatchers.Main) {
                            lastUri = starUri
                            thumbnailRequestKey++
                            processingProgress = 100
                            localizedToast(
                                context,
                                "Đã lưu Star Trails từ " + frames.size + " khung hình" +
                                    if (postProcessed.last()) "." else " (cần kiểm tra lại metadata).",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    } else {
                        localizedToast(
                            context,
                            "Không thể ghép vệt sao từ phiên này. Hãy thử lại với máy ổn định hơn.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                } else {
                    localizedToast(
                        context,
                        "Cần ít nhất 2 khung hình để tạo vệt sao. Hãy thử lại.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (failure: Throwable) {
                android.util.Log.e("FUJI_STAR_TRAILS", "Star Trails session failed", failure)
                outputUri?.let { runCatching { context.contentResolver.delete(it, null, null) } }
                localizedToast(
                    context,
                    "Star Trails gặp lỗi: " + (failure.message ?: "không rõ nguyên nhân"),
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                activeCapture.flashMode = ImageCapture.FLASH_MODE_OFF
                starTrailTimerJob?.cancel()
                starTrailTimerJob = null
                frames.forEach { runCatching { it.delete() } }
                starTrailCaptureInProgress = false
                starTrailStopRequested = false
                starTrailFrameCount = 0
                starTrailStartedAtMillis = 0L
                starTrailElapsedSeconds = 0
                delay(350)
                isProcessing = false
                processingProgress = 0
                processingEtaSeconds = -1
            }
        }
    }

    fun startContinuousBurst() {
        if (burstMode || burstSessionJob?.isActive == true) return
        if (lunaNovaMode != "off" || rawCaptureMode == "raw") {
            android.util.Log.d("FUJI_BURST", "Long-press burst ignored while LunaNova is selected")
            return
        }
        if (nightShotMode == "star_trails" || starTrailCaptureInProgress) {
            android.util.Log.d("FUJI_BURST", "Long-press burst ignored while Star Trails is active")
            return
        }
        val activeCapture = imageCapture
        val activeCamera = camera
        val unsupported = when {
            !captureSetupReady || activeCapture == null || activeCamera == null -> "Camera chưa sẵn sàng."
            isProcessing || livePhotoCaptureInProgress || nightShotCaptureInProgress || bracketCaptureActive ->
                "Camera đang xử lý một tác vụ khác."
            timerSec > 0 -> "Hãy tắt Hẹn giờ trước khi chụp liên tục."
            hdrBracketMode || focusBracketMode -> "Hãy tắt Bracketing trước khi chụp liên tục."
            rawCaptureMode != "jpeg" || activeCapture.outputFormat != ImageCapture.OUTPUT_FORMAT_JPEG ->
                "Burst cần định dạng JPEG thường; hãy tắt RAW/RAW+JPEG."
            livePhotoEnabled -> "Burst chưa hỗ trợ Live Photo."
            else -> null
        }
        if (unsupported != null) {
            android.util.Log.i("FUJI_BURST", "Long-press burst ignored: $unsupported")
            return
        }
        // The nullable camera state was validated above; capture stable non-null references
        // for the asynchronous producer/consumer lifetime.
        val burstCapture = checkNotNull(activeCapture)
        val burstCamera = checkNotNull(activeCamera)

        val captureInfo = runCatching { Camera2CameraInfo.from(burstCamera.cameraInfo) }.getOrNull()
        val focal = captureInfo?.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
            ?.firstOrNull()?.let { "%.1f mm".format(Locale.US, it) } ?: ""
        val aperture = captureInfo?.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES)
            ?.firstOrNull()?.let { "f/%.1f".format(Locale.US, it) } ?: ""
        val actualIso = if (manualIsoEnabled) manualIso else latestCamera2Iso.get().coerceAtLeast(0)
        val actualShutterNs = if (manualShutterEnabled) manualShutterNs else latestCamera2ShutterNs.get().coerceAtLeast(0L)
        val shutterLabel = if (actualShutterNs > 0L) {
            val seconds = actualShutterNs / 1_000_000_000.0
            if (seconds >= 0.5) "%.1fs".format(Locale.US, seconds)
            else "1/" + (1.0 / seconds).roundToInt() + "s"
        } else ""
        val sessionId = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
        val originalFlashMode = burstCapture.flashMode
        val burstStartedAtMs = SystemClock.elapsedRealtime()
        val hudCountAtStart = UiRecompositionCounters.hudCompositionCount()
        val zoomCountAtStart = UiRecompositionCounters.zoomCompositionCount()
        val droppedReportsAtStart = CameraFrameMetricsDiagnostics.totalDroppedCallbackReportCount()
        val aeAtStart = aeLocked
        val afAtStart = focusLocked

        burstStopRequested = false
        burstFrameCount = 0
        burstMode = true
        aeLockedAtCapture = aeAtStart
        afLockedAtCapture = afAtStart
        CrashContextDiagnostics.recordUiEvent(
            "BURST_START queueCapacity=6 requestIntervalMs=125 mode=${if (nightShotMode == "night") "Night Shot" else "Pro"} AE-L=$aeAtStart AF-L=$afAtStart"
        )

        burstSessionJob = scope.launch {
            val capturedFrames = Channel<FujifilmBurstFrameRequest>(capacity = Channel.RENDEZVOUS)
            val pending = ArrayDeque<Deferred<Unit>>()
            var submittedFrames = 0
            var finalizedFrames = 0
            var failedFrames = 0
            var initialFramePending = true
            var firstFrameSavedElapsedMs: Long? = null
            var lastFrameSavedElapsedMs: Long? = null

            suspend fun finishFrame(frame: FujifilmBurstFrameRequest) {
                val uri = frame.uri
                if (uri == null) {
                    failedFrames++
                    android.util.Log.w("FUJI_BURST", "Frame ${frame.frameIndex + 1} failed before MediaStore save")
                    return
                }
                val finished = finalizeFujifilmBurstFrame(
                    context = context,
                    uri = uri,
                    focal = focal,
                    aperture = aperture,
                    shutter = shutterLabel,
                    iso = if (actualIso > 0) actualIso.toString() else "AUTO",
                    captureTimestampMillis = frame.captureTimestampMillis,
                    captureLatencyMs = SystemClock.elapsedRealtime() - frame.requestElapsedRealtimeMs
                )
                if (!finished.published) {
                    failedFrames++
                    CaptureDiagnostics.recordWarning(
                        context,
                        "Burst khung ${frame.frameIndex + 1} chưa được công bố: ${finished.errorMessage ?: "lỗi MediaStore"}."
                    )
                    return
                }
                finalizedFrames++
                firstFrameSavedElapsedMs = firstFrameSavedElapsedMs ?: frame.frameSavedElapsedRealtimeMs
                lastFrameSavedElapsedMs = frame.frameSavedElapsedRealtimeMs
                val captureWindowMs = (lastFrameSavedElapsedMs!! - firstFrameSavedElapsedMs!!).coerceAtLeast(1L)
                val achievedFps = if (finalizedFrames > 1) {
                    (finalizedFrames - 1) * 1000.0 / captureWindowMs
                } else {
                    0.0
                }
                val runtime = Runtime.getRuntime()
                val heapBytes = (runtime.totalMemory() - runtime.freeMemory()).coerceAtLeast(0L)
                CaptureDiagnostics.record(
                    context,
                    CaptureDiagnosticEntry(
                        timestamp = frame.captureTimestampMillis,
                        mode = if (nightShotMode == "night") "Night Shot Burst" else "$mode Burst",
                        filter = appPrefs.getString("selected_filter", "Không") ?: "Không",
                        watermarkEnabled = finished.watermarkEnabled,
                        watermarkPrinted = finished.watermarkPrinted,
                        outputWidth = finished.width,
                        outputHeight = finished.height,
                        stageTimesMs = finished.stageTimesMs,
                        peakMemoryBytes = maxOf(heapBytes, CaptureDiagnostics.peakMemoryBytes()),
                        burstFramesPerSecond = achievedFps,
                        aeLocked = aeAtStart,
                        afLocked = afAtStart,
                        hudRecompositions = (UiRecompositionCounters.hudCompositionCount() - hudCountAtStart).coerceAtLeast(0L),
                        zoomRecompositions = (UiRecompositionCounters.zoomCompositionCount() - zoomCountAtStart).coerceAtLeast(0L),
                        droppedFrameReports = (CameraFrameMetricsDiagnostics.totalDroppedCallbackReportCount() - droppedReportsAtStart).coerceAtLeast(0L),
                        errorMessage = finished.errorMessage
                    )
                )
                if (finished.errorMessage != null) {
                    android.util.Log.w("FUJI_BURST", "Frame ${frame.frameIndex + 1} saved with warnings: ${finished.errorMessage}")
                }
                withContext(Dispatchers.Main.immediate) {
                    captureTimestampForThumbnail = frame.captureTimestampMillis
                    captureStartedRealtimeForThumbnail = frame.requestElapsedRealtimeMs
                    lastUri = uri
                    thumbnailRequestKey++
                    burstFrameCount = finalizedFrames
                }
            }

            val consumerJob = launch {
                for (frame in capturedFrames) {
                    runCatching { finishFrame(frame) }.onFailure {
                        failedFrames++
                        android.util.Log.e("FUJI_BURST", "Burst frame finalization failed index=${frame.frameIndex + 1}", it)
                        CaptureDiagnostics.recordWarning(
                            context,
                            "Burst khung ${frame.frameIndex + 1} lỗi: ${it.message ?: it.javaClass.simpleName}."
                        )
                    }
                }
            }
            try {
                runCatching { burstCapture.flashMode = ImageCapture.FLASH_MODE_OFF }
                    .onFailure { android.util.Log.w("FUJI_BURST", "Could not disable flash for continuous capture", it) }
                while (true) {
                    while ((!burstStopRequested || initialFramePending) && pending.size < Tuning.CAMERA_BURST_QUEUE_CAPACITY) {
                        if (camera !== activeCamera || imageCapture !== activeCapture || !captureSetupReady) {
                            burstStopRequested = true
                            initialFramePending = false
                            localizedToast(context, "Burst đã dừng vì camera vừa đổi cấu hình.", Toast.LENGTH_SHORT).show()
                            break
                        }
                        val frameIndex = submittedFrames++
                        val frameTimestamp = System.currentTimeMillis()
                        val requestRealtime = SystemClock.elapsedRealtime()
                        pending.addLast(async(Dispatchers.IO) {
                            val savedUri = saveBurstFrame(
                                context = context,
                                capture = burstCapture,
                                executor = mainExecutor,
                                sessionId = sessionId,
                                frameIndex = frameIndex,
                                folder = "Burst",
                                filePrefix = "FUJI_BURST",
                                publishOnSave = false
                            )
                            capturedFrames.send(
                                FujifilmBurstFrameRequest(
                                    frameIndex = frameIndex,
                                    uri = savedUri,
                                    captureTimestampMillis = frameTimestamp,
                                    requestElapsedRealtimeMs = requestRealtime,
                                    frameSavedElapsedRealtimeMs = SystemClock.elapsedRealtime()
                                )
                            )
                        })
                        initialFramePending = false
                        if (!burstStopRequested) delay(Tuning.CAMERA_BURST_REQUEST_INTERVAL_MS)
                    }
                    if (pending.isEmpty()) break
                    try {
                        // A task completes when its saved frame is handed to the consumer.
                        // The watermark/export work continues independently on the consumer.
                        pending.removeFirst().await()
                    } catch (requestFailure: Throwable) {
                        failedFrames++
                        android.util.Log.e("FUJI_BURST", "Burst request failed", requestFailure)
                    }
                }
            } catch (failure: Throwable) {
                android.util.Log.e("FUJI_BURST", "Continuous capture stopped unexpectedly", failure)
                CaptureDiagnostics.recordWarning(context, "Burst dừng do lỗi: ${failure.message ?: failure.javaClass.simpleName}.")
            } finally {
                while (pending.isNotEmpty()) {
                    runCatching { pending.removeFirst().await() }.onFailure {
                        failedFrames++
                        android.util.Log.e("FUJI_BURST", "Could not flush pending capture request", it)
                    }
                }
                capturedFrames.close()
                runCatching { consumerJob.join() }.onFailure {
                    android.util.Log.e("FUJI_BURST", "Could not finish burst export queue", it)
                }
                runCatching { burstCapture.flashMode = originalFlashMode }
                burstMode = false
                burstStopRequested = false
                val durationMs = (SystemClock.elapsedRealtime() - burstStartedAtMs).coerceAtLeast(1L)
                val captureWindowMs = if (firstFrameSavedElapsedMs != null && lastFrameSavedElapsedMs != null) {
                    (lastFrameSavedElapsedMs!! - firstFrameSavedElapsedMs!!).coerceAtLeast(1L)
                } else 0L
                val achievedFps = if (finalizedFrames > 1 && captureWindowMs > 0L) {
                    (finalizedFrames - 1) * 1000.0 / captureWindowMs
                } else 0.0
                val summary = "BURST_STOP frames=$finalizedFrames failed=$failedFrames submitted=$submittedFrames " +
                    "sessionMs=$durationMs captureWindowMs=$captureWindowMs fps=${"%.2f".format(Locale.US, achievedFps)} " +
                    "queueCapacity=${Tuning.CAMERA_BURST_QUEUE_CAPACITY} requestIntervalMs=${Tuning.CAMERA_BURST_REQUEST_INTERVAL_MS}"
                android.util.Log.i("FUJI_BURST", summary)
                CrashContextDiagnostics.recordUiEvent(summary)
                if (finalizedFrames >= 2 && achievedFps < Tuning.CAMERA_BURST_MIN_TARGET_FPS) {
                    CaptureDiagnostics.recordWarning(
                        context,
                        "Burst đạt ${"%.2f".format(Locale.US, achievedFps)} khung/giây, thấp hơn mục tiêu ${Tuning.CAMERA_BURST_MIN_TARGET_FPS} khung/giây trên thiết bị này."
                    )
                }
                localizedToast(
                    context,
                    if (finalizedFrames > 0) "Đã lưu $finalizedFrames khung Burst." else "Burst không lưu được khung ảnh nào.",
                    Toast.LENGTH_SHORT
                ).show()
                burstSessionJob = null
            }
        }
    }

    fun stopContinuousBurst() {
        if (burstMode) {
            burstStopRequested = true
            CrashContextDiagnostics.recordUiEvent("BURST_STOP_REQUESTED")
        }
    }

    fun takePhoto() {
        if (burstMode) return
        val captureTimestampMillis = System.currentTimeMillis()
        val captureFilterPreset = activeFilter.trim().ifBlank { "None" }
        captureTimestampForThumbnail = captureTimestampMillis
        captureStartedRealtimeForThumbnail = SystemClock.elapsedRealtime()
        aeLockedAtCapture = aeLocked
        afLockedAtCapture = focusLocked
        hudRecompositionsAtCapture = UiRecompositionCounters.hudCompositionCount()
        zoomRecompositionsAtCapture = UiRecompositionCounters.zoomCompositionCount()
        droppedFrameReportsAtCapture = CameraFrameMetricsDiagnostics.totalDroppedCallbackReportCount()
        val needsCriticalBatteryProtection = !batteryCharging &&
            batteryPercent in 0..5 &&
            (nightShotMode != "off" || lunaNovaMode == "nova1" || starTrailCaptureInProgress)
        if (needsCriticalBatteryProtection) {
            localizedToast(
                context,
                AppLanguageManager.localizedContext(context).getString(R.string.battery_processing_blocked),
                Toast.LENGTH_LONG
            ).show()
            return
        }
        val rawModeConflictsWithComputationalCapture = !nativeImageProcessingEnabled && (
            (mode == "Pro" && rawCaptureMode == "raw" &&
                (nightShotMode != "off" || lunaNovaMode != "off" || uhdCaptureEnabled || fhdCaptureEnabled ||
                    uhdPlusCaptureEnabled || burstMode || hdrBracketMode || focusBracketMode)) ||
            (mode == "Pro" && rawCaptureMode == "raw" &&
                (nightShotMode != "off" || uhdCaptureEnabled || fhdCaptureEnabled ||
                    uhdPlusCaptureEnabled || burstMode || hdrBracketMode || focusBracketMode))
        )
        if (rawModeConflictsWithComputationalCapture) {
            localizedToast(
                context,
                "RAW không kết hợp với LunaNova, Night Shot, Burst hoặc Bracketing. Hãy tắt chế độ tính toán hoặc chuyển định dạng về JPEG.",
                Toast.LENGTH_LONG
            ).show()
            return
        }
        if (bracketCaptureActive) {
            localizedToast(context, "Đang hoàn tất chuỗi Bracketing hiện tại…", Toast.LENGTH_SHORT).show()
            return
        }
        if (hdrBracketMode) {
            localizedToast(context, "HDR đã bị vô hiệu hóa theo yêu cầu NO-HDR.", Toast.LENGTH_LONG).show()
            return
        }
        if (!livePhotoEnabled && (hdrBracketMode || focusBracketMode) &&
            mode == "Pro" && nightShotMode == "off" &&
            rawCaptureMode == "jpeg" && lunaNovaMode == "off" &&
            !uhdCaptureEnabled && !fhdCaptureEnabled && !uhdPlusCaptureEnabled
        ) {
            if (!captureSetupReady || camera == null || imageCapture == null || isProcessing ||
                nightShotCaptureInProgress || starTrailCaptureInProgress
            ) return
            val activeCamera = camera ?: return
            val activeCapture = imageCapture ?: return
            val cameraInfo = runCatching { Camera2CameraInfo.from(activeCamera.cameraInfo) }.getOrNull()
            val minimumFocusDistance = cameraInfo?.getCameraCharacteristic(
                CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE
            ) ?: 0f
            val afModes = cameraInfo?.getCameraCharacteristic(
                CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES
            )
            val exposureRange = activeCamera.cameraInfo.exposureState.exposureCompensationRange
            val exposureStep = activeCamera.cameraInfo.exposureState.exposureCompensationStep.toFloat()
            if (focusBracketMode && (minimumFocusDistance <= 0f ||
                afModes?.contains(CameraCharacteristics.CONTROL_AF_MODE_OFF) != true)
            ) {
                localizedToast(context, "Camera không công bố hỗ trợ lấy nét thủ công để Focus Bracketing.", Toast.LENGTH_LONG).show()
                return
            }
            if (hdrBracketMode && (exposureStep <= 0f || exposureRange.lower == exposureRange.upper)) {
                localizedToast(context, "Camera không công bố dải bù trừ phơi sáng cho HDR Bracketing.", Toast.LENGTH_LONG).show()
                return
            }
            localView.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            val useHdrBracket = hdrBracketMode
            scope.launch {
                bracketCaptureActive = true
                bracketCompletedFrames = 0
                val bracketSavedUris = ArrayList<Uri>()
                val sessionId = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
                val originalEv = activeCamera.cameraInfo.exposureState.exposureCompensationIndex
                var focusRestoreRequired = false
                var bracketTargetFrames = if (useHdrBracket) 3 else 5
                try {
                    if (timerSec > 0) {
                        for (seconds in timerSec downTo 1) {
                            countdown = seconds
                            delay(1000)
                        }
                        countdown = 0
                    }
                    val positions: List<Float> = if (useHdrBracket) {
                        listOf(-2f, 0f, 2f).map { ev ->
                            val offset = (ev / exposureStep).roundToInt()
                            (originalEv + offset).coerceIn(exposureRange.lower, exposureRange.upper).toFloat()
                        }.distinct()
                    } else {
                        listOf(
                            minimumFocusDistance,
                            minimumFocusDistance * 0.75f,
                            minimumFocusDistance * 0.50f,
                            minimumFocusDistance * 0.25f,
                            0f
                        )
                    }
                    bracketTargetFrames = positions.size
                    for ((index, value) in positions.withIndex()) {
                        if (useHdrBracket) {
                            activeCamera.cameraControl.setExposureCompensationIndex(value.roundToInt())
                            delay(280)
                        } else {
                            focusRestoreRequired = true
                            val focused = runCatching { applyManualFocus(activeCamera, value) }.isSuccess
                            if (!focused) {
                                localizedToast(context, "Không thể đặt khoảng nét ${index + 1}; dừng Focus Bracketing.", Toast.LENGTH_LONG).show()
                                break
                            }
                            delay(420)
                        }
                        val uri = runCatching {
                            saveBurstFrame(
                                context = context,
                                capture = activeCapture,
                                executor = mainExecutor,
                                sessionId = sessionId,
                                frameIndex = index,
                                folder = if (useHdrBracket) "HDR-Bracketing" else "Focus-Bracketing",
                                filePrefix = if (useHdrBracket) "FUJI_HDR_BRACKET" else "FUJI_FOCUS_BRACKET"
                            )
                        }.onFailure {
                            android.util.Log.w("FUJI_BRACKET", "Bracket frame ${index + 1} failed; continuing", it)
                        }.getOrNull()
                        if (uri != null) { bracketSavedUris += uri; bracketCompletedFrames++ }
                    }
                } finally {
                    if (useHdrBracket) {
                        runCatching { activeCamera.cameraControl.setExposureCompensationIndex(originalEv) }
                    }
                    if (focusRestoreRequired) {
                        runCatching { applyAutoFocus(activeCamera) }
                        manualFocus = 0f
                        milkyWayInfinityFocusEnabled = false
                    }
                    countdown = 0
                    bracketCaptureActive = false
                }
                var mergedBracketUri: Uri? = null
                var bracketMergeDurationMs = -1L
                if (bracketSavedUris.size >= 2) {
                    val bracketMergeStartedAtMs = SystemClock.elapsedRealtime()
                    isProcessing = true
                    processingProgress = 0
                    processingLabel = if (useHdrBracket) "Đang ghép HDR Bracketing" else "Đang ghép Focus Stack"
                    try {
                        mergedBracketUri = withContext(Dispatchers.IO) {
                            NightShotProcessor.mergeBracketUrisIntoNewImage(
                                context = context,
                                frameUris = bracketSavedUris,
                                mode = if (useHdrBracket) NightShotProcessor.MergeMode.HDR_BRACKET
                                    else NightShotProcessor.MergeMode.FOCUS_STACK,
                                onProgress = { progress ->
                                    mainExecutor.execute {
                                        processingProgress = progress.coerceIn(0, 100)
                                        processingLabel = if (useHdrBracket) {
                                            "HDR Fusion · đang ghép vùng phơi sáng"
                                        } else {
                                            "Focus Stack · đang chọn vùng nét"
                                        }
                                    }
                                }
                            )
                        }
                    } finally {
                        bracketMergeDurationMs = SystemClock.elapsedRealtime() - bracketMergeStartedAtMs
                        isProcessing = false
                        processingProgress = 0
                    }
                }
                if (mergedBracketUri != null) {
                    val finalUri = mergedBracketUri!!
                    val exportStageDurations = linkedMapOf<String, Long>()
                    val bracketInfo = runCatching { Camera2CameraInfo.from(activeCamera.cameraInfo) }.getOrNull()
                    val bracketFocal = bracketInfo
                        ?.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
                        ?.firstOrNull()?.let { "%.1f mm".format(Locale.US, it) } ?: ""
                    val bracketAperture = bracketInfo
                        ?.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES)
                        ?.firstOrNull()?.let { "f/%.1f".format(Locale.US, it) } ?: ""
                    val watermarkWasRequested = WatermarkPreferences.isEnabled(appPrefs)
                    val watermarkStartedAtMs = SystemClock.elapsedRealtime()
                    val stamped = withContext(Dispatchers.IO) {
                        runCatching {
                            WatermarkFinalizer.ensure(
                                context,
                                finalUri,
                                bracketFocal,
                                bracketAperture,
                                if (useHdrBracket) "HDR Bracketing" else "Focus Stack",
                                latestCamera2Iso.get().takeIf { it > 0 }?.toString() ?: "AUTO",
                                                                onStageDuration = { stage, duration -> exportStageDurations[stage] = duration },
                                captureTimestampMillis = captureTimestampMillis,
                                            filterPresetOverride = captureFilterPreset
                            )
                        }.onFailure {
                            android.util.Log.e("FUJI_BRACKET", "Final filter/watermark export failed; merged source retained", it)
                        }.getOrDefault(false)
                    }
                    val watermarkDurationMs = SystemClock.elapsedRealtime() - watermarkStartedAtMs
                    val metadataPublished = withContext(Dispatchers.IO) {
                        runCatching { finalizeCapturedImageMetadata(context, finalUri) }
                            .onFailure { android.util.Log.w("FUJI_BRACKET", "Could not finalize merged photo metadata", it) }
                            .getOrDefault(false)
                    }
                    val dimensions = withContext(Dispatchers.IO) {
                        CaptureDiagnostics.readImageDimensions(context, finalUri)
                    }
                    val runtime = Runtime.getRuntime()
                    val sampledHeapBytes = (runtime.totalMemory() - runtime.freeMemory()).coerceAtLeast(0L)
                    CaptureDiagnostics.record(
                        context,
                        CaptureDiagnosticEntry(
                            timestamp = captureTimestampMillis,
                            mode = if (useHdrBracket) "HDR Bracketing" else "Focus Bracketing",
                            filter = appPrefs.getString("selected_filter", "Không") ?: "Không",
                            watermarkEnabled = watermarkWasRequested,
                            watermarkPrinted = watermarkWasRequested && stamped,
                            outputWidth = dimensions.first,
                            outputHeight = dimensions.second,
                            stageTimesMs = mapOf(
                                "Chụp" to -1L,
                                "Ghép" to bracketMergeDurationMs,
                                "Nâng" to -1L,
                                "Bộ lọc" to (exportStageDurations["Bộ lọc"] ?: -1L),
                                "Watermark" to (exportStageDurations["Watermark"] ?: watermarkDurationMs),
                                "Mã hóa" to (exportStageDurations["Mã hóa"] ?: -1L),
                                "Ghi file" to (exportStageDurations["Ghi file"] ?: -1L)
                            ),
                            peakMemoryBytes = sampledHeapBytes,
                                    hudRecompositions = (UiRecompositionCounters.hudCompositionCount() - hudRecompositionsAtCapture).coerceAtLeast(0L),
zoomRecompositions = (UiRecompositionCounters.zoomCompositionCount() - zoomRecompositionsAtCapture).coerceAtLeast(0L),
droppedFrameReports = (CameraFrameMetricsDiagnostics.totalDroppedCallbackReportCount() - droppedFrameReportsAtCapture).coerceAtLeast(0L)
                        )
                    )
                    if (!metadataPublished) {
                        android.util.Log.w("FUJI_BRACKET", "Merged output retained without metadata confirmation")
                    }
                    lastUri = finalUri
                    thumbnailRequestKey++
                }
                val mergeMessage = when {
                    bracketSavedUris.size < 2 -> "Không đủ khung hình để ghép; các ảnh chụp thành công vẫn được giữ."
                    mergedBracketUri != null -> "Đã ghép ảnh tổng hợp và vẫn giữ ${bracketSavedUris.size} ảnh gốc."
                    else -> "Ghép ảnh chưa thành công; toàn bộ ảnh gốc vẫn được giữ."
                }
                localizedToast(
                    context,
                    "${if (useHdrBracket) "HDR Bracketing" else "Focus Bracketing"}: đã lưu $bracketCompletedFrames/$bracketTargetFrames khung. $mergeMessage",
                    Toast.LENGTH_LONG
                ).show()
            }
            return
        }
        if (nightShotMode == "star_trails" && starTrailCaptureInProgress) {
            starTrailStopRequested = true
            localizedToast(context, "Đang dừng Star Trails sau khung hình hiện tại…", Toast.LENGTH_SHORT).show()
            return
        }
        if (zoomBarInteractionActive || zoomAnimationActive) {
            localizedToast(
                context,
                "Đang thay đổi tiêu cự; hãy chụp sau khi zoom ổn định.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        if (!captureSetupReady || camera == null || imageCapture == null) {
            CrashContextDiagnostics.recordUiEvent("SHUTTER_BLOCKED cameraReady=$captureSetupReady interface=$selectedCameraInterface")
            localizedToast(context, "Camera đang đồng bộ, hãy chụp lại khi preview ổn định.", Toast.LENGTH_SHORT).show()
            return
        }
        if (captureSubmissionInFlight || capturePipelineInFlight || isProcessing ||
            livePhotoCaptureInProgress || nightShotCaptureInProgress || starTrailCaptureInProgress
        ) return
        if (!cameraGraphRecoveryRetryDispatching) {
            // A fresh user shutter starts a new retry budget. Auto-retry dispatch
            // keeps the existing budget so one request can never recurse indefinitely.
            cameraGraphRecoveryRetryPending = false
            cameraGraphRecoveryRetryUsed = false
            cameraGraphRecoveryRetrySignature = ""
            cameraGraphRecoveryStartGeneration = -1
        }
        if (mode == "Pro" && nightShotMode == "star_trails") {
            val activeCapture = imageCapture ?: return
            val activeCamera = camera ?: return
            startStarTrailSession(activeCapture, activeCamera)
            return
        }
        scope.launch {
            if (timerSec > 0) {
                for (s in timerSec downTo 1) {
                    countdown = s
                    delay(1000)
                }
                countdown = 0
            }
            // Resolve the active camera/use case after the timer, because the user may rotate
            // or switch lenses while the countdown is running.
            var capture = imageCapture ?: return@launch
            val activeCamera = camera ?: return@launch
            val captureBindGeneration = cameraBindGeneration
            val captureZoomState = activeCamera.cameraInfo.zoomState.value
            val captureZoomAssessment = Camera2Info.opticalZoomAssessment(
                activeCameraDetails,
                activePhysicalCameraDetails,
                camera2Inventory
            )
            val captureCameraReportedMaximum = Camera2Info.cameraReportedZoomMax(
                activeCameraDetails,
                captureZoomState?.maxZoomRatio ?: 1f
            )
            val captureZoomPlan = resolveZoomExecutionPlan(
                requestedZoomRatio = zoomSel,
                minimumCameraRatio = captureZoomState?.minZoomRatio ?: 1f,
                cameraReportedMaximum = captureCameraReportedMaximum,
                assessment = captureZoomAssessment
            )
            val captureRequestedZoomRatio = captureZoomPlan.effectiveZoomRatio
            val captureActualCameraZoomRatio = zoomFromCaptureResult
                .takeIf { it.isFinite() && it > 0f }
                ?: captureZoomState?.zoomRatio
                ?: captureZoomPlan.cameraControlZoomRatio
            val captureLensBaseRatio = cameraLensBaseZoomRatio(
                activeEquivalent35Mm = activeCameraDetails?.eq35Mm ?: activeCameraDetails?.eq35MmMaximum,
                mainEquivalent35Mm = captureZoomAssessment.mainEquivalent35Mm,
                activeCameraIsLogical = activeCameraDetails?.isLogicalMulti == true,
                activeCameraFacing = activeCameraDetails?.facing,
                activeCameraParentId = activeCameraDetails?.parentId
            )
            val captureActualTotalZoomRatio = captureActualCameraZoomRatio * captureLensBaseRatio
            // Camera2 CaptureResult zoom is local to a standalone tele camera. Convert
            // it back to primary-lens space so the final JPEG receives only residual crop.
            val captureDigitalCropRatio =
                (captureRequestedZoomRatio / captureActualTotalZoomRatio.coerceAtLeast(0.01f))
                    .coerceAtLeast(1f)
            android.util.Log.i(
                "FUJI_ZOOM_CAPTURE_PLAN",
                "requestedTotal=$captureRequestedZoomRatio plannedCamera=${captureZoomPlan.cameraControlZoomRatio} " +
                    "captureResultCamera=$captureActualCameraZoomRatio digitalCrop=$captureDigitalCropRatio " +
                    "cameraMax=${captureZoomPlan.cameraControlMaximum} totalMax=${captureZoomPlan.totalSelectableMaximum}"
            )
            val captureIsUltraHdr = false
            val captureUseSoftwareHdr = false
            val captureUseDeviceProcessing = nativeImageProcessingEnabled &&
                !captureIsUltraHdr && capture.outputFormat != ImageCapture.OUTPUT_FORMAT_RAW &&
                capture.outputFormat != ImageCapture.OUTPUT_FORMAT_RAW_JPEG
            val captureUseLivePhoto = livePhotoEnabled
            val captureRawOnly = capture.outputFormat == ImageCapture.OUTPUT_FORMAT_RAW
            val lunaNovaSelected = !nativeImageProcessingEnabled && !livePhotoEnabled &&
                mode in setOf("Photo", "Pro") &&
                lunaNovaMode == LunaNovaCapturePolicy.MODE_NOVA_1
            val novaJpegCaptureAllowed = LunaNovaCapturePolicy.supportsStackedJpegCapture(
                cameraMode = mode,
                // Nova 1 is JPEG-only; reject both RAW and RAW+JPEG output formats.
                imageCaptureUsesRaw = capture.outputFormat != ImageCapture.OUTPUT_FORMAT_JPEG,
                ultraHdr = captureIsUltraHdr,
                burstMode = burstMode,
                hdrBracketMode = hdrBracketMode,
                focusBracketMode = focusBracketMode,
                nativeProcessingEnabled = nativeImageProcessingEnabled,
                livePhotoEnabled = livePhotoEnabled
            )
            val captureUseLunaNova = lunaNovaSelected && novaJpegCaptureAllowed
            val captureLunaNovaModeLabel = "Luna Nova 1"
            if (lunaNovaSelected && !captureUseLunaNova) {
                val reason = "Luna Nova 1 cần Photo/Pro, JPEG thường, không RAW, không Burst hoặc Bracketing."
                LunaNovaDiagnostics.record(context, "CAPTURE_REJECTED", reason)
                localizedToast(context, reason, Toast.LENGTH_LONG).show()
                return@launch
            }
            if (captureUseLunaNova) {
                LunaNovaDiagnostics.record(
                    context,
                    "CAPTURE_REQUESTED",
                    "mode=Luna Nova 1; cameraMode=$mode; frames=8; output=60MP; zoom=$zoomSel"
                )
            }
            val captureUseNightShot = !nativeImageProcessingEnabled && !livePhotoEnabled &&
                mode == "Pro" && nightShotMode == "night" && !captureUseLunaNova
            val captureUseMilkyWayStack = captureUseNightShot && !front &&
                kotlin.math.abs(zoomSel - 1f) < 0.08f && milkyWayStackEnabled &&
                rawCaptureMode == "jpeg" && !captureRawOnly &&
                !burstMode && !hdrBracketMode && !focusBracketMode
            if (milkyWayStackEnabled && captureUseNightShot && !captureUseMilkyWayStack) {
                localizedToast(
                    context,
                    "Milky Way Stack cần Photo/JPEG 1x; hãy tắt RAW, UHD, FHD, Burst và Bracketing.",
                    Toast.LENGTH_LONG
                ).show()
                return@launch
            }
            val captureUseUhdPlusAlgorithm = false
            val captureUseUhdAlgorithm = false
            val captureUseFhdAlgorithm = false
            val captureAtOneX = captureUseLunaNova ||
                kotlin.math.abs(zoomSel - 1f) < 0.08f
            val captureNightShotExtension = false
            val captureNightDurationSeconds = nightShotDurationSeconds.coerceIn(3, 10)
            val captureNightTargetFrames = NightShotFramePlan.targetFrames(captureNightDurationSeconds)
            val captureNightStartedAtNanos = SystemClock.elapsedRealtimeNanos()
            // Luna Nova 1 uses one eight-frame native stack.
                        val captureUsesMultiFrameStack = captureUseLunaNova ||
                (captureUseNightShot && !captureNightShotExtension)
            var temporaryAeLockApplied = false
            var temporaryAeManualFallbackApplied = false
            var temporaryAwbLockApplied = false
            var temporaryAfLockApplied = false
            var stackLocksReleased = false
            fun releaseStackCaptureLocks() {
                if (stackLocksReleased) return
                stackLocksReleased = true
                if (temporaryAeLockApplied) runCatching { applyCameraAeLock(activeCamera, false) }
                if (temporaryAeManualFallbackApplied) runCatching { applyAutoExposure(activeCamera) }
                if (temporaryAwbLockApplied) runCatching { applyCameraAwbLock(activeCamera, false) }
                if (temporaryAfLockApplied) runCatching { applyAutoFocus(activeCamera) }
                CrashContextDiagnostics.recordUiEvent(
                    "MULTIFRAME_LOCKS_RELEASED AE=$temporaryAeLockApplied AE_MANUAL_FALLBACK=$temporaryAeManualFallbackApplied " +
                        "AWB=$temporaryAwbLockApplied AF=$temporaryAfLockApplied"
                )
            }
            if (captureUsesMultiFrameStack) {
                temporaryAeLockApplied = !aeLocked && !manualExposure &&
                    applyCameraAeLockAndAwait(activeCamera, true)
                temporaryAwbLockApplied = !manualColorTempEnabled &&
                    runCatching { applyCameraAwbLock(activeCamera, true) }.getOrDefault(false)
                temporaryAfLockApplied = !focusLocked && manualFocus <= 0f && !milkyWayInfinityFocusEnabled &&
                    runCatching { applyCameraAfLock(activeCamera, true) }.getOrDefault(false)
                aeLockedAtCapture = aeLocked || temporaryAeLockApplied
                afLockedAtCapture = focusLocked || temporaryAfLockApplied
                CrashContextDiagnostics.recordUiEvent(
                    "MULTIFRAME_LOCKS_APPLIED mode=${if (captureUseNightShot) "NightShot" else lunaNovaMode} " +
                        "AE=$temporaryAeLockApplied AWB=$temporaryAwbLockApplied AF=$temporaryAfLockApplied"
                )
                if (temporaryAeLockApplied || temporaryAwbLockApplied || temporaryAfLockApplied) {
                    // XPAN applies a short sensor-settle interval before a still.
                    // Keep the validated LunaNova capture timing unchanged.
                    delay(if (captureUseNightShot) 250L else 50L)
                }
            }
            // Haptic feedback is synchronous and does not wait for camera capture.
            localView.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            if (appPrefs.getBoolean("shutter_sound_enabled", true)) {
                if (captureUseLunaNova || captureUseNightShot) {
                    CameraSoundEngine.playBurstShutter(context)
                } else {
                    playConfiguredShutterSound(context)
                }
            }
            // Shutter feedback is intentionally confined to a brief highlight at the top
            // edge. A full-frame black curtain looks like preview loss during capture and
            // hides the live CameraX stream while filters/watermark are being exported.
            scope.launch {
                shutterEffectProgress.snapTo(0f)
                shutterEffectProgress.animateTo(1f, tween(55, easing = FastOutSlowInEasing))
                delay(45L)
                shutterEffectProgress.animateTo(0f, tween(110, easing = FastOutSlowInEasing))
            }
            // Freeze display rotation and the active camera's sensor-relative rotation for
            // this still capture. CameraX combines target rotation with SENSOR_ORIENTATION.
            // Freeze the physical handset orientation tracked by OrientationEventListener.
            // PreviewView/Display.rotation may remain portrait while the handset is landscape.
            val captureRotation = targetRotation
            val captureIsLandscape = DeviceRotationPolicy.isLandscapeCaptureRotation(captureRotation)
            // One height/width ratio source is shared by the Preview frame and saved-photo crop.
            // Landscape uses the reciprocal height/width ratio; the selected crop still applies.
            val xHalfFrameIsLandscape = if (xHalfModeEnabled) {
                XHalfModePolicy.frameIsLandscapeForPhysicalRotation(captureIsLandscape)
            } else captureIsLandscape
            val selectedFrameHeightOverWidth = if (xHalfModeEnabled) {
                XHalfModePolicy.outputHeightOverWidth(xHalfFrameIsLandscape)
            } else {
                aspectRatioForOrientation(ratioIdx, captureIsLandscape)
            }
            val outputHeightOverWidth = selectedFrameHeightOverWidth
            // Orientation detection uses the camera's neutral width/height ratio and never crops to it.
            val expectedOrientationAspectRatio = if (xHalfFrameIsLandscape) 4f / 3f else 3f / 4f
            if (captureRotation != targetRotation ||
                boundCameraRotation != captureRotation ||
                boundCameraLandscape != captureIsLandscape
            ) {
                // Never save a frame with the old orientation/crop after the display rotated.
                targetRotation = captureRotation
                localizedToast(context, "Đang đồng bộ hướng cảm biến, hãy chụp lại sau một chút.", Toast.LENGTH_SHORT).show()
                return@launch
            }
            capture.targetRotation = captureRotation
            // Capturing a still must not rotate the live PreviewView or the fixed landscape HUD.
            // X Half's still orientation is carried by ImageCapture/EXIF; the preview graph
            // remains in the app's landscape coordinate system before, during and after capture.
            previewUseCase?.targetRotation = initialDeviceRotation
            analysisUseCase?.targetRotation = initialDeviceRotation
            val captureRotationDegrees = runCatching {
                activeCamera.cameraInfo.getSensorRotationDegrees(captureRotation)
            }.getOrDefault(0)
            val name = "FUJI_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "$name.jpg")
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/FujifilmMode")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val rawValues = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "$name.dng")
                put(MediaStore.Images.Media.MIME_TYPE, "image/x-adobe-dng")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/FujifilmMode/RAW")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            if (captureUseNightShot) {
                nightShotCaptureInProgress = true
                nightShotCapturedFrameCount = 0
                nightShotTargetFrameCount = captureNightTargetFrames
            }
            if (captureUseLunaNova || captureUseNightShot) {
                val previewSnapshot = runCatching { previewView.bitmap }.getOrNull()
                val previewSnapshotUsable = previewSnapshot?.let { snapshot ->
                    runCatching {
                        val x1 = (snapshot.width / 4).coerceIn(0, (snapshot.width - 1).coerceAtLeast(0))
                        val x2 = (snapshot.width / 2).coerceIn(0, (snapshot.width - 1).coerceAtLeast(0))
                        val x3 = ((snapshot.width * 3) / 4).coerceIn(0, (snapshot.width - 1).coerceAtLeast(0))
                        val y1 = (snapshot.height / 4).coerceIn(0, (snapshot.height - 1).coerceAtLeast(0))
                        val y2 = (snapshot.height / 2).coerceIn(0, (snapshot.height - 1).coerceAtLeast(0))
                        val y3 = ((snapshot.height * 3) / 4).coerceIn(0, (snapshot.height - 1).coerceAtLeast(0))
                        isUsablePreviewSnapshot(
                            intArrayOf(
                                snapshot.getPixel(x1, y1), snapshot.getPixel(x2, y1), snapshot.getPixel(x3, y1),
                                snapshot.getPixel(x1, y2), snapshot.getPixel(x2, y2), snapshot.getPixel(x3, y2),
                                snapshot.getPixel(x1, y3), snapshot.getPixel(x2, y3), snapshot.getPixel(x3, y3)
                            )
                        )
                    }.getOrDefault(false)
                } ?: false
                frozenPreviewBitmap = if (previewSnapshotUsable) {
                    previewSnapshot?.asImageBitmap()
                } else {
                    null
                }
                // Freeze only a real frame with visible pixel information. A null or
                // all-black Surface snapshot must never cover the live camera preview.
                previewFreezeEffect = if (previewSnapshotUsable) {
                    if (captureUseNightShot) "night" else "nova"
                } else {
                    "off"
                }
                if (!previewSnapshotUsable) {
                    android.util.Log.w(
                        "FUJI_PREVIEW_FREEZE",
                        "No usable preview snapshot; keep the live PreviewView visible."
                    )
                }
                multiFrameHoldActive = true
                multiFrameRenderStarted = false
                multiFrameCapturedFrames = 0
                multiFrameTargetFrames = when {
                    captureUseNightShot -> captureNightTargetFrames
                    captureUseLunaNova -> LunaNovaCapturePolicy.FRAME_COUNT
                    else -> 1
                }
                isProcessing = true
                processingProgress = 0
                processingEtaSeconds = -1
                processingLabel = when {
                    captureUseLunaNova -> "Luna Nova 1 · đang chụp khung đầu tiên"
                    else -> "Night Shot · đang chụp khung đầu tiên"
                }
            }
// JPEG_INTERMEDIATE_ALLOWLIST: CameraX capture JPEG is an IS_PENDING source frame; final photo is rewritten through WatermarkFinalizer/ImageSink.
            val output = ImageCapture.OutputFileOptions.Builder(
                context.contentResolver,
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                values
            ).build()
// JPEG_INTERMEDIATE_ALLOWLIST: CameraX capture JPEG is an IS_PENDING source frame; final photo is rewritten through WatermarkFinalizer/ImageSink.
            val rawOutput = ImageCapture.OutputFileOptions.Builder(
                context.contentResolver,
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                rawValues
            ).build()
            var activeLivePhotoRecording: Recording? = null
            var captureRequestAtMs = SystemClock.elapsedRealtime()
            // CameraX RAW+JPEG emits two onImageSaved callbacks in unspecified order.
            // Keep the CameraGraph lease until both output files have completed.
            val captureOutputCallbackLease = CaptureOutputCallbackLease(
                expectedCallbacks = if (capture.outputFormat == ImageCapture.OUTPUT_FORMAT_RAW_JPEG) 2 else 1
            )
            fun markCaptureOutputCallbackComplete() {
                captureSubmissionInFlight = captureOutputCallbackLease.onCallbackCompleted()
            }
            val imageSavedCallback = object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(result: ImageCapture.OutputFileResults) {
                        markCaptureOutputCallbackComplete()
                        val callbackAtMs = SystemClock.elapsedRealtime()
                        val saved = result.savedUri
                        val isRawCallback = result.imageFormat == ImageFormat.RAW_SENSOR
                        if (isRawCallback && saved != null) {
                            context.contentResolver.update(
                                saved,
                                ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) },
                                null,
                                null
                            )
                            android.util.Log.i("FUJI_RAW", "DNG saved: $saved")
                            if (captureRawOnly) {
                                localizedToast(
                                    context,
                                    "Đã lưu ảnh RAW DNG gốc vào Pictures/FujifilmMode/RAW.",
                                    Toast.LENGTH_LONG
                                ).show()
                                isProcessing = false
                                processingProgress = 0
                                processingEtaSeconds = -1
                                capturePipelineInFlight = false
                            }
                            // RAW+JPEG still owns the same CameraGraph until its JPEG callback.
                            return
                        }
                        if (captureRawOnly) {
                            localizedToast(context, "Camera không trả về dữ liệu RAW_SENSOR hợp lệ.", Toast.LENGTH_LONG).show()
                            isProcessing = false
                            capturePipelineInFlight = false
                            return
                        }
                        // Keep the one-retry budget until the complete multi-frame pipeline
                        // finishes; a JPEG source callback alone does not mean Nova/Night Shot succeeded.
                        // The callback counter above releases the graph only after every
                        // expected RAW/JPEG output callback has completed, in either callback order.
                        if (captureNightShotExtension) {
                            nightShotCaptureInProgress = false
                        }
                        if (saved != null) {
                            // Keep the original JPEG private (IS_PENDING=1) until the selected
                            // look and watermark have been committed and verified by ImageSink.
                            android.util.Log.d(
                                "FUJI_CAPTURE",
                                "STILL_HELD_PENDING_FOR_FILTERED_COMMIT uri=$saved filter=$captureFilterPreset"
                            )
                            if (captureNightShotExtension && captureUseNightShot) {
                                multiFrameHoldActive = false
                                multiFrameRenderStarted = false
                            }
                            val info = runCatching { Camera2CameraInfo.from(activeCamera.cameraInfo) }.getOrNull()
                            val focal = info?.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
                                ?.firstOrNull()?.let { "%.1f mm".format(Locale.US, it) } ?: ""
                            val aperture = info?.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES)
                                ?.firstOrNull()?.let { "f/%.1f".format(Locale.US, it) } ?: ""
                            val actualIso = if (manualIsoEnabled) manualIso else latestCamera2Iso.get().coerceAtLeast(0)
                            val actualShutterNs = if (manualShutterEnabled) manualShutterNs else latestCamera2ShutterNs.get().coerceAtLeast(0L)
                            val shutterLabel = if (actualShutterNs > 0L) {
                                val seconds = actualShutterNs / 1_000_000_000.0
                                if (seconds >= 0.5) "%.1fs".format(Locale.US, seconds)
                                else "1/" + (1.0 / seconds).roundToInt() + "s"
                            } else ""
                            isProcessing = true
                            processingProgress = 4
                            processingEtaSeconds = -1
                            val supirRequested = appPrefs.getBoolean("uhd_coming_soon", false)
                            processingLabel = when {
                                captureIsUltraHdr -> "Đang giữ nguyên dữ liệu Ultra HDR"
                                captureUseLunaNova -> "Luna Nova 1 · chuẩn bị ghép 8 khung"
                                captureUseLunaNova -> "Luna Nova 1 · chuẩn bị ghép 8 khung"
                                captureUseLunaNova -> "Luna Nova 1 · chuẩn bị ghép 8 khung"
                                captureUseMilkyWayStack -> "Night Shot Milky Way · chuẩn bị căn chỉnh 8 khung"
                                captureUseNightShot -> "Night Shot · chuẩn bị căn chỉnh và ghép nhiều khung"
                                captureUseSoftwareHdr -> "Đang xử lý Software HDR"
                                else -> "Ảnh đang được xử lý"
                            }
                            // ImageCapture-specific still options are configured on its
                            // CaptureRequest builder. Do not clear Camera2CameraControl here:
                            // its options are persistent live-preview controls, including zoom,
                            // manual focus, exposure, white balance and face-detection state.
                            // Clearing them after every still caused a visible camera reset.
                            android.util.Log.d(
                                "FUJI_CAPTURE_CONTROL",
                                "LIVE_OPTIONS_PRESERVED zoom=${zoomSel} multiFrame=$captureUsesMultiFrameStack"
                            )
                            var captureRejectionReason: CaptureRejectionReason? = null
                            var rejectedOutputDimensions = 0 to 0
                            var captureFilterExportFailed =
                                !captureIsUltraHdr && !captureRawOnly && captureFilterPreset != "None"
                            CameraPostProcessingScope.launch {
                                var captureStageDurationMs =
                                    (callbackAtMs - captureRequestAtMs).coerceAtLeast(0L)
                                var mergeDurationMs = -1L
                                var outputResolutionDurationMs = -1L
                                var watermarkDurationMs = -1L
                                var watermarkVerifiedForCapture = false
                                val watermarkExpectedForCapture =
                                    WatermarkPreferences.isEnabled(appPrefs) && !captureIsUltraHdr
                                val exportStageDurations = linkedMapOf<String, Long>()
                                val stageDimensions = linkedMapOf<String, String>()
                                fun recordStageDuration(stage: String, duration: Long) {
                                    exportStageDurations[stage] =
                                        (exportStageDurations[stage] ?: 0L) + duration.coerceAtLeast(0L)
                                }
                                suspend fun recordStageDimensions(stage: String) {
                                    if (!captureUseLunaNova) return
                                    val dimensions = withContext(Dispatchers.IO) {
                                        CaptureDiagnostics.readImageDimensions(context, saved)
                                    }
                                    if (dimensions.first > 0 && dimensions.second > 0) {
                                        stageDimensions[stage] = "${dimensions.first}x${dimensions.second}"
                                    }
                                }
                                try {
                                // Publish a small preview of the first valid JPEG immediately,
                                // before multi-frame stacking, AI render, HDR or watermark work.
                                val immediateFilteredThumbnail = withContext(Dispatchers.IO) {
                                    createCapturedLookThumbnail(context, saved, captureFilterPreset)
                                }
                                withContext(Dispatchers.Main.immediate) {
                                    lastUri = saved
                                    captureTimestampForThumbnail = captureTimestampMillis
                                    captureStartedRealtimeForThumbnail = SystemClock.elapsedRealtime()
                                    latestAlbumThumbnail = immediateFilteredThumbnail?.asImageBitmap()
                                }
                                android.util.Log.i(
                                    "FUJI_THUMBNAIL",
                                    "IMMEDIATE_FILTERED_THUMB uri=$saved filter=$captureFilterPreset " +
                                        "success=${immediateFilteredThumbnail != null}; finalJpegCommit=pending"
                                )
                                recordStageDimensions("JPEG CameraX ban đầu")
                                var nightShotMerged = false
                                var lunaNovaCapturedFrameCount = 0
                                var lunaNovaFailureReason: String? = null
                                if ((captureUseNightShot || captureUseLunaNova) &&
                                    (!captureNightShotExtension || captureUseLunaNova)
                                ) {
                                    val stackedFrames = mutableListOf<File>()
                                    val bufferedFrames = ArrayList<Triple<Int, File, NightShotFrameCaptureResult>>()
                                    val acceptedFrameFiles = ArrayList<Pair<Int, File>>()
                                    var bufferedFrameBytes = 0L
                                    val maxBufferedFrameBytes = (Runtime.getRuntime().maxMemory() / 5L)
                                        .coerceIn(24L * 1024L * 1024L, 64L * 1024L * 1024L)
                                    val firstFrame = File(context.cacheDir, "fuji-stack-first-" + System.nanoTime() + ".jpg")
                                    try {
                                        if (NightShotProcessor.copyUriToFile(context, saved, firstFrame)) {
                                            var lunaNovaExposureReady = true
                                            if (captureUseLunaNova && !aeLocked && !manualExposure && !temporaryAeLockApplied) {
                                                // Some Camera2 devices do not implement CONTROL_AE_LOCK even in
                                                // standard Auto mode. Pin the exact exposure recorded in the first
                                                // JPEG before requesting the remaining stack frames. This keeps
                                                // the existing same-exposure/no-HDR Nova contract rather than
                                                // collecting auto-exposure brackets that the native model rejects.
                                                val firstExposure = withContext(Dispatchers.IO) {
                                                    runCatching {
                                                        val exif = androidx.exifinterface.media.ExifInterface(firstFrame.absolutePath)
                                                        val seconds = exif.getAttributeDouble(
                                                            androidx.exifinterface.media.ExifInterface.TAG_EXPOSURE_TIME,
                                                            Double.NaN
                                                        )
                                                        val isoValue = exif.getAttributeInt(
                                                            androidx.exifinterface.media.ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY,
                                                            exif.getAttributeInt(
                                                                androidx.exifinterface.media.ExifInterface.TAG_ISO_SPEED_RATINGS,
                                                                -1
                                                            )
                                                        )
                                                        seconds to isoValue
                                                    }.onFailure {
                                                        android.util.Log.w("FUJI_LUNANOVA", "Could not read first-frame exposure metadata", it)
                                                    }.getOrNull()
                                                }
                                                val cameraInfo = runCatching {
                                                    Camera2CameraInfo.from(activeCamera.cameraInfo)
                                                }.getOrNull()
                                                val capabilities = cameraInfo?.let {
                                                    runCatching {
                                                        it.getCameraCharacteristic(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)
                                                    }.getOrNull()
                                                }
                                                val exposureRange = cameraInfo?.let {
                                                    runCatching {
                                                        it.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE)
                                                    }.getOrNull()
                                                }
                                                val sensitivityRange = cameraInfo?.let {
                                                    runCatching {
                                                        it.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)
                                                    }.getOrNull()
                                                }
                                                val exposureNs = firstExposure?.first
                                                    ?.takeIf { it.isFinite() && it > 0.0 }
                                                    ?.let { (it * 1_000_000_000.0).toLong() }
                                                val isoValue = firstExposure?.second
                                                val canPinExactExposure =
                                                    capabilities?.contains(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR) == true &&
                                                    exposureRange != null &&
                                                    sensitivityRange != null &&
                                                    exposureNs != null &&
                                                    isoValue != null &&
                                                    exposureNs in exposureRange &&
                                                    isoValue in sensitivityRange
                                                if (canPinExactExposure) {
                                                    val applied = applyManualExposureAndAwait(
                                                        activeCamera,
                                                        isoValue!!,
                                                        exposureNs!!
                                                    )
                                                    if (applied) {
                                                        temporaryAeManualFallbackApplied = true
                                                        delay(70L)
                                                        android.util.Log.i(
                                                            "FUJI_LUNANOVA",
                                                            "AE_LOCK_UNAVAILABLE_MANUAL_EXPOSURE_PINNED exposureNs=$exposureNs iso=$isoValue"
                                                        )
                                                        LunaNovaDiagnostics.record(
                                                            context,
                                                            "AE_MANUAL_FALLBACK_APPLIED",
                                                            "exposureNs=$exposureNs; iso=$isoValue; source=firstFrameExif"
                                                        )
                                                    } else {
                                                        lunaNovaExposureReady = false
                                                    }
                                                } else {
                                                    lunaNovaExposureReady = false
                                                    val reason = when {
                                                        firstExposure == null || exposureNs == null || isoValue == null ->
                                                            "Không đọc được ISO/tốc độ màn trập EXIF của khung đầu tiên."
                                                        capabilities?.contains(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR) != true ->
                                                            "Thiết bị không hỗ trợ manual sensor và AE lock cũng không khả dụng."
                                                        exposureRange == null || sensitivityRange == null ->
                                                            "Thiết bị không công bố dải phơi sáng/ISO manual sensor."
                                                        else ->
                                                            "Thông số phơi sáng khung đầu tiên nằm ngoài dải manual sensor của camera."
                                                    }
                                                    LunaNovaDiagnostics.recordFailure(
                                                        context,
                                                        "EXPOSURE_STABILIZATION_UNAVAILABLE",
                                                        "stage=exposure_lock_preflight; reason=$reason; firstFrameExifAvailable=${firstExposure != null}",
                                                        IllegalStateException(reason)
                                                    )
                                                    android.util.Log.e("FUJI_LUNANOVA", "Cannot stabilize same-exposure stack: $reason")
                                                    lunaNovaFailureReason = reason
                                                }
                                            }
                                            if (flashPulseEnabled) {
                                                runCatching { capture.flashMode = ImageCapture.FLASH_MODE_OFF }
                                            }
                                            stackedFrames.add(firstFrame)
                                            acceptedFrameFiles.add(1 to firstFrame)
                                            var acceptedFrameCount = 1
                                            val maxFrames = when {
                                                captureUseNightShot -> captureNightTargetFrames
                                                captureUseLunaNova -> LunaNovaCapturePolicy.FRAME_COUNT
                                                else -> 1
                                            }
                                            withContext(Dispatchers.Main.immediate) {
                                                multiFrameCapturedFrames = stackedFrames.size
                                                multiFrameTargetFrames = maxFrames
                                            }
                                            if (captureUseNightShot) {
                                                withContext(Dispatchers.Main) {
                                                    nightShotCapturedFrameCount = stackedFrames.size
                                                    nightShotTargetFrameCount = maxFrames
                                                }
                                            }
                                            // Keep two still requests in flight. CameraX still serializes sensor
                                            // exposures internally, but a small bounded queue overlaps its
                                            // JPEG/file callback work and avoids an idle gap between requests.
                                            // The device's actual sensor/ISP throughput remains authoritative.
                                            var consecutiveCaptureFailures = 0
                                            var closedGraphFailureReason: String? = null
                                            var stoppedForStorage = false
                                            var stoppedForBattery = false
                                            var stoppedForDuration = false
                                            val captureNightDeadlineNanos = captureNightStartedAtNanos +
                                                captureNightDurationSeconds.coerceIn(3, 10) * 1_000_000_000L
                                            var stopSubmitting = captureUseLunaNova && !lunaNovaExposureReady
                                            var nextFrameNumber = acceptedFrameCount + 1
                                            val pendingCaptures = ArrayDeque<Deferred<Triple<Int, File, NightShotFrameCaptureResult>>>()
                                            val frameSensorTimestamps = ArrayList<Long>(maxFrames)
                                            var lastNightShotUiProgressAtMs = 0L
                                            var deepBurstUsed = false
                                            var deepBurstCapturedFrames = 0
                                            // Never unbind CameraX or close its preview session during a user burst.
                                            // The exclusive Camera2 session destroyed/recreated the preview surface,
                                            // which caused gray blocks and intermittent camera loss.
                                            val deepBurstEligible = false
                                            if (captureUseNightShot || captureUseLunaNova
                                            ) {
                                                android.util.Log.i(
                                                    "FUJI_DEEP_BURST",
                                                    "Exclusive Camera2 session switching disabled; keep active CameraX session bound."
                                                )
                                            }
                                            if (deepBurstEligible) {
                                                val logicalCameraId = runCatching {
                                                    CameraKit.cameraIdOf(activeCamera.cameraInfo)
                                                }.getOrNull()
                                                if (logicalCameraId != null) {
                                                    withContext(Dispatchers.Main.immediate) {
                                                        processingLabel = "Deep Camera2 · kiểm tra cảm biến và luồng YUV"
                                                    }
                                                    val deepRequestedFrames = when {
                                                        captureUseNightShot -> captureNightTargetFrames.coerceIn(2, 80)
                                                        captureUseLunaNova -> LunaNovaCapturePolicy.MINIMUM_FRAMES
                                                        else -> 8
                                                    }
                                                    val deepWindowMs = if (captureUseNightShot) {
                                                        captureNightDurationSeconds.coerceIn(3, 10) * 1_000L
                                                    } else 1_600L
                                                    val deepResult = captureDeepCamera2Burst(
                                                        logicalCameraId,
                                                        deepRequestedFrames,
                                                        deepWindowMs,
                                                        captureRotationDegrees
                                                    )
                                                    val engineCapture = deepResult.first
                                                    val cameraXRestored = deepResult.second
                                                    if (cameraXRestored && imageCapture != null) {
                                                        capture = imageCapture ?: capture
                                                    }
                                                    if (engineCapture != null) {
                                                        val (deepFrameFile, stats, plan) = engineCapture
                                                        android.util.Log.i(
                                                            "FUJI_DEEP_SENSOR",
                                                            "deepCapture physicalCameraId=${stats.activePhysicalId ?: "unreported"} " +
                                                                "frames=${stats.capturedCount} merged=${stats.mergedCount} " +
                                                                "fps=${"%.1f".format(Locale.US, stats.achievedFps)}"
                                                        )
                                                        acceptedFrameFiles.add(2 to deepFrameFile)
                                                        acceptedFrameCount = 2
                                                        nextFrameNumber = 3
                                                        deepBurstUsed = true
                                                        deepBurstCapturedFrames = stats.capturedCount
                                                        frameSensorTimestamps.addAll(stats.frameTimestampsNs)
                                                        stopSubmitting = true
                                                        withContext(Dispatchers.Main.immediate) {
                                                            multiFrameCapturedFrames = stats.capturedCount
                                                            multiFrameTargetFrames = deepRequestedFrames
                                                            if (captureUseNightShot) {
                                                                nightShotCapturedFrameCount = stats.capturedCount
                                                                nightShotTargetFrameCount = deepRequestedFrames
                                                            }
                                                            processingLabel = "Deep Camera2 · đã thu ${stats.capturedCount} khung YUV"
                                                            processingProgress = maxOf(processingProgress, 20)
                                                        }
                                                        android.util.Log.i(
                                                            "FUJI_DEEP_BURST",
                                                            "FUSED_INPUTS cameraId=$logicalCameraId yuv=" +
                                                                "${plan.chosenYuvSize.width}x${plan.chosenYuvSize.height} " +
                                                                "sensorFrames=${stats.capturedCount} mergeFiles=2"
                                                        )
                                                    } else if (!cameraXRestored) {
                                                        stopSubmitting = true
                                                        android.util.Log.e(
                                                            "FUJI_DEEP_BURST",
                                                            "CameraX fallback disabled because CameraX could not rebind; first JPEG retained"
                                                        )
                                                    } else {
                                                        android.util.Log.w(
                                                            "FUJI_DEEP_BURST",
                                                            "Camera2 path unavailable; continuing with CameraX multi-frame fallback"
                                                        )
                                                    }
                                                } else {
                                                    android.util.Log.w(
                                                        "FUJI_DEEP_BURST",
                                                        "Active logical Camera2 ID unavailable; using CameraX stack"
                                                    )
                                                }
                                            }
                                            // Use a two-deep CameraX request queue for Nova only when the
                                            // active HAL explicitly advertises burst capture on FULL/LEVEL_3
                                            // hardware and the device is below MODERATE thermal pressure.
                                            // We never assume a faster sensor cadence: CameraX/HAL timestamps
                                            // still determine the real FPS and the one-retry graph recovery remains.
                                            val stackQueueCameraInfo = runCatching {
                                                Camera2CameraInfo.from(activeCamera.cameraInfo)
                                            }.getOrNull()
                                            val stackHardwareLevel = stackQueueCameraInfo?.let { info ->
                                                runCatching {
                                                    info.getCameraCharacteristic(
                                                        CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL
                                                    )
                                                }.getOrNull()
                                            }
                                            val stackRequestCapabilities = stackQueueCameraInfo?.let { info ->
                                                runCatching {
                                                    info.getCameraCharacteristic(
                                                        CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES
                                                    )
                                                }.getOrNull()
                                            }
                                            val maxInFlightCaptures = CameraStackQueuePolicy.maxInFlightCaptures(
                                                captureUseLunaNova = captureUseLunaNova,
                                                captureUseNightShot = captureUseNightShot,
                                                captureUseMilkyWayStack = captureUseMilkyWayStack,
                                                hardwareLevel = stackHardwareLevel,
                                                requestCapabilities = stackRequestCapabilities,
                                                thermalStatus = thermalStatusState.value
                                            )
                                            android.util.Log.i(
                                                "FUJI_BURST_PIPELINE",
                                                "mode=${if (captureUseNightShot) "NightShot" else lunaNovaMode} " +
                                                    "targetFps=8 queueDepth=$maxInFlightCaptures captureMode=MINIMIZE_LATENCY " +
                                                    "zslRequested=true noiseReduction=FAST_OR_HAL_FAST edge=FAST"
                                            )

                                            while (
                                                (acceptedFrameCount < maxFrames &&
                                                    (!captureUseNightShot || SystemClock.elapsedRealtimeNanos() < captureNightDeadlineNanos)) ||
                                                    pendingCaptures.isNotEmpty()
                                            ) {
                                                while (!stopSubmitting &&
                                                    pendingCaptures.size < maxInFlightCaptures &&
                                                    acceptedFrameCount + pendingCaptures.size < maxFrames
                                                ) {
                                                    // Never submit a stacked frame through a stale ImageCapture
                                                    // after a camera graph transition or lifecycle shutdown.
                                                    if (!captureSetupReady ||
                                                        cameraBindGeneration != captureBindGeneration ||
                                                        camera !== activeCamera || imageCapture !== capture
                                                    ) {
                                                        stopSubmitting = true
                                                        val graphFailure = "CameraGraph changed during multi-frame capture; stopped before submitting another frame."
                                                        if (captureUseLunaNova) {
                                                            lunaNovaFailureReason = graphFailure
                                                            LunaNovaDiagnostics.record(
                                                                context,
                                                                "CAMERA_GRAPH_CHANGED_DURING_CAPTURE",
                                                                "frameAttempt=$nextFrameNumber; accepted=$acceptedFrameCount; generation=$captureBindGeneration->$cameraBindGeneration"
                                                            )
                                                        }
                                                        android.util.Log.e(
                                                            "FUJI_BURST_PIPELINE",
                                                            "$graphFailure generation=$captureBindGeneration current=$cameraBindGeneration"
                                                        )
                                                        break
                                                    }
                                                    if (captureUseNightShot &&
                                                        SystemClock.elapsedRealtimeNanos() >= captureNightDeadlineNanos
                                                    ) {
                                                        stoppedForDuration = true
                                                        stopSubmitting = true
                                                        break
                                                    }
                                                    if ((captureUseNightShot || captureUseMilkyWayStack ||
                                                            captureUseLunaNova) &&
                                                        !batteryCharging && batteryPercent in 0..5
                                                    ) {
                                                        stoppedForBattery = true
                                                        stopSubmitting = true
                                                        break
                                                    }
                                                    if ((captureUseNightShot || captureUseMilkyWayStack) &&
                                                        context.cacheDir.usableSpace < 256L * 1024L * 1024L
                                                    ) {
                                                        stoppedForStorage = true
                                                        stopSubmitting = true
                                                        break
                                                    }
                                                    val frameNumber = nextFrameNumber++
                                                    val nextFrame = File(
                                                        context.cacheDir,
                                                        "fuji-stack-" + System.nanoTime() + "-" + frameNumber + ".jpg"
                                                    )
                                                    if (captureUseLunaNova || captureUseNightShot) {
                                                        CameraSoundEngine.playBurstShutter(context)
                                                    }
                                                    pendingCaptures.addLast(async(Dispatchers.IO) {
                                                        val captureResult = NightShotProcessor.captureFrameToFile(
                                                            capture, nextFrame, rotationOverrideDegrees = captureRotationDegrees
                                                        )
                                                        Triple(frameNumber, nextFrame, captureResult)
                                                    })
                                                    val progressUiNow = SystemClock.elapsedRealtime()
                                                    val publishNightShotProgress = !captureUseNightShot ||
                                                        frameNumber == 2 || frameNumber >= maxFrames ||
                                                        progressUiNow - lastNightShotUiProgressAtMs >= 250L
                                                    if (publishNightShotProgress) {
                                                        if (captureUseNightShot) lastNightShotUiProgressAtMs = progressUiNow
withContext(Dispatchers.Main) {
                                                        val expectedFrame = acceptedFrameCount + pendingCaptures.size
                                                        processingLabel = when {
                                                            captureUseLunaNova ->
                                                                "Luna Nova 1: thu khung $expectedFrame/$maxFrames"
                                                            captureUseLunaNova ->
                                                                "Luna Nova 1: thu khung $expectedFrame/$maxFrames"
                                                            captureUseLunaNova ->
                                                                "Luna Nova 1: thu khung $expectedFrame/$maxFrames"
                                                            captureUseMilkyWayStack ->
                                                                "Night Shot Milky Way: thu khung $expectedFrame/$maxFrames"
                                                            captureUseNightShot ->
                                                                "Night Shot: thu khung $expectedFrame/$maxFrames"
                                                            else -> "Multi-frame: chụp khung $expectedFrame/$maxFrames"
                                                        }
                                                        processingProgress = if (captureUseNightShot) {
                                                            (5 + acceptedFrameCount * 19 / maxFrames).coerceAtMost(24)
                                                        } else if (captureUseMilkyWayStack || captureUseLunaNova ||
                                                            captureUseLunaNova
                                                        ) {
                                                            (8 + acceptedFrameCount * 16 / maxFrames).coerceAtMost(24)
                                                        } else (8 + acceptedFrameCount * 3).coerceAtMost(24)
                                                    }
                                                    }
                                                }

                                                if (pendingCaptures.isEmpty()) break
                                                val (frameNumber, nextFrame, captureResult) = pendingCaptures.removeFirst().await()
                                                if (!captureResult.success) {
                                                    runCatching { nextFrame.delete() }
                                                    val frameFailureReason = captureResult.failureReason
                                                        ?: "CameraX returned an unsuccessful frame without a reason"
                                                    val frameCameraGraphClosed =
                                                        frameFailureReason.contains("closed", ignoreCase = true) &&
                                                            (frameFailureReason.contains("graph", ignoreCase = true) ||
                                                                frameFailureReason.contains("session", ignoreCase = true))
                                                    android.util.Log.e(
                                                        "FUJI_BURST_PIPELINE",
                                                        "FRAME_CAPTURE_FAILED frame=$frameNumber mode=${if (captureUseLunaNova) captureLunaNovaModeLabel else if (captureUseNightShot) "Night Shot" else "multi-frame"} " +
                                                            "accepted=$acceptedFrameCount cameraGraphClosed=$frameCameraGraphClosed reason=$frameFailureReason"
                                                    )
                                                    CrashContextDiagnostics.recordUiEvent(
                                                        "BURST_FRAME_CAPTURE_FAILED frame=$frameNumber accepted=$acceptedFrameCount " +
                                                            "graphClosed=$frameCameraGraphClosed reason=$frameFailureReason"
                                                    )
                                                    if (captureUseLunaNova) {
                                                        LunaNovaDiagnostics.record(
                                                            context,
                                                            "FRAME_CAPTURE_FAILED",
                                                            "frameAttempt=$frameNumber; validFrames=$acceptedFrameCount; " +
                                                                "mode=$captureLunaNovaModeLabel; graphClosed=$frameCameraGraphClosed; reason=$frameFailureReason"
                                                        )
                                                    }
                                                    if (frameCameraGraphClosed && (captureUseLunaNova || captureUseNightShot)) {
                                                        // Defer graph recovery until every already-submitted frame has
                                                        // been drained and the final valid-frame count is known.
                                                        stopSubmitting = true
                                                        closedGraphFailureReason = frameFailureReason
                                                    }
                                                    consecutiveCaptureFailures++
                                                    android.util.Log.w(
                                                        "FUJI_NIGHTSHOT",
                                                        "Capture attempt failed (frame " + frameNumber + ", " +
                                                            consecutiveCaptureFailures + "/3); keeping " +
                                                            acceptedFrameCount + " valid frames"
                                                    )
                                                    if (consecutiveCaptureFailures >= 3) stopSubmitting = true
                                                    continue
                                                }

                                                consecutiveCaptureFailures = 0
                                                val frameJpegBytes = captureResult.jpegBytes
                                                val frameAccepted = if (frameJpegBytes != null && frameJpegBytes.isNotEmpty()) {
                                                    val nextBufferedBytes = bufferedFrameBytes + frameJpegBytes.size.toLong()
                                                    if (nextBufferedBytes <= maxBufferedFrameBytes) {
                                                        bufferedFrames.add(Triple(frameNumber, nextFrame, captureResult))
                                                        bufferedFrameBytes = nextBufferedBytes
                                                        true
                                                    } else {
                                                        // RAM cap prevents OOM on long 30/50-frame Night Shot stacks.
                                                        // Only frames beyond the cap spill to cache during acquisition.
                                                        val spillSaved = withContext(Dispatchers.IO) {
                                                            NightShotProcessor.persistCapturedFrameToCache(nextFrame, captureResult)
                                                        }
                                                        if (spillSaved) {
                                                            android.util.Log.w(
                                                                "FUJI_FRAME_BUFFER",
                                                                "FRAME_BUFFER_SPILL frame=$frameNumber bytes=${frameJpegBytes.size} reason=RAM_BUDGET capBytes=$maxBufferedFrameBytes"
                                                            )
                                                            CrashContextDiagnostics.recordUiEvent(
                                                                "FRAME_BUFFER_SPILL frame=$frameNumber bytes=${frameJpegBytes.size} capBytes=$maxBufferedFrameBytes"
                                                            )
                                                        }
                                                        spillSaved
                                                    }
                                                } else {
                                                    // RAW+JPEG capture paths already materialized their internal cache JPEG.
                                                    nextFrame.exists() && nextFrame.length() > 0L
                                                }
                                                if (!frameAccepted) {
                                                    runCatching { nextFrame.delete() }
                                                    consecutiveCaptureFailures++
                                                    android.util.Log.e(
                                                        "FUJI_FRAME_BUFFER",
                                                        "Could not retain frame=$frameNumber; failures=$consecutiveCaptureFailures"
                                                    )
                                                    if (consecutiveCaptureFailures >= 3) stopSubmitting = true
                                                    continue
                                                }
                                                acceptedFrameFiles.add(frameNumber to nextFrame)
                                                acceptedFrameCount++
                                                captureResult.sensorTimestampNanos?.let { sensorTimestamp ->
                                                    frameSensorTimestamps += sensorTimestamp
                                                    android.util.Log.i(
                                                        "FUJI_SENSOR_TIMESTAMP",
                                                        "mode=${if (captureUseNightShot) "NightShot" else lunaNovaMode} frame=$frameNumber timestampNs=$sensorTimestamp"
                                                    )
                                                    CrashContextDiagnostics.recordUiEvent(
                                                        "SENSOR_TIMESTAMP mode=${if (captureUseNightShot) "NightShot" else lunaNovaMode} frame=$frameNumber ns=$sensorTimestamp"
                                                    )
                                                }
                                                val captureProgressUiNow = SystemClock.elapsedRealtime()
                                                val publishAcceptedFrameProgress = !captureUseNightShot ||
                                                    acceptedFrameCount == 2 || acceptedFrameCount >= maxFrames ||
                                                    captureProgressUiNow - lastNightShotUiProgressAtMs >= 250L
                                                if (publishAcceptedFrameProgress) {
                                                    if (captureUseNightShot) lastNightShotUiProgressAtMs = captureProgressUiNow
withContext(Dispatchers.Main.immediate) {
                                                    multiFrameCapturedFrames = acceptedFrameCount
                                                }
                                                if (captureUseNightShot) {
                                                    withContext(Dispatchers.Main) {
                                                        nightShotCapturedFrameCount = acceptedFrameCount
                                                    }
                                                }
                                                }
                                            }

                                            if (captureUseNightShot && acceptedFrameCount < maxFrames &&
                                                SystemClock.elapsedRealtimeNanos() >= captureNightDeadlineNanos
                                            ) stoppedForDuration = true
                                            val burstElapsedMs = ((SystemClock.elapsedRealtimeNanos() - captureNightStartedAtNanos) / 1_000_000L).coerceAtLeast(1L)
                                            releaseStackCaptureLocks()
                                            val cacheStageStartedAtMs = SystemClock.elapsedRealtime()
                                            val failedBufferedFrameNumbers = HashSet<Int>()
                                            withContext(Dispatchers.IO) {
                                                bufferedFrames.forEach { (frameNumber, frameFile, frameResult) ->
                                                    if (!NightShotProcessor.persistCapturedFrameToCache(frameFile, frameResult)) {
                                                        failedBufferedFrameNumbers += frameNumber
                                                        runCatching { frameFile.delete() }
                                                        android.util.Log.e("FUJI_FRAME_BUFFER", "FRAME_BUFFER_MATERIALIZE_FAILED frame=$frameNumber")
                                                    }
                                                }
                                            }
                                            if (failedBufferedFrameNumbers.isNotEmpty()) {
                                                acceptedFrameFiles.removeAll { it.first in failedBufferedFrameNumbers }
                                            }
                                            bufferedFrames.clear()
                                            bufferedFrameBytes = 0L
                                            stackedFrames.clear()
                                            acceptedFrameFiles.sortedBy { it.first }.forEach { (_, frameFile) ->
                                                if (frameFile.exists() && frameFile.length() > 0L) stackedFrames.add(frameFile)
                                            }
                                            if (captureUseNightShot) {
                                                withContext(Dispatchers.Main.immediate) {
                                                    nightShotCapturedFrameCount = stackedFrames.size
                                                    multiFrameCapturedFrames = stackedFrames.size
                                                }
                                            }
                                            val cacheStageElapsedMs = SystemClock.elapsedRealtime() - cacheStageStartedAtMs
                                            android.util.Log.i(
                                                "FUJI_FRAME_BUFFER",
                                                "FRAME_BUFFER_FLUSH frames=${stackedFrames.size} elapsedMs=$cacheStageElapsedMs captureElapsedMs=$burstElapsedMs"
                                            )
                                            CrashContextDiagnostics.recordUiEvent(
                                                "FRAME_BUFFER_FLUSH mode=${if (captureUseNightShot) "NightShot" else lunaNovaMode} frames=${stackedFrames.size} cacheStageMs=$cacheStageElapsedMs captureMs=$burstElapsedMs"
                                            )
                                            val actualStackFrameCount = if (deepBurstUsed) {
                                                deepBurstCapturedFrames
                                            } else {
                                                stackedFrames.size
                                            }
                                            withContext(Dispatchers.Main.immediate) {
                                                multiFrameCapturedFrames = actualStackFrameCount
                                                if (captureUseNightShot) nightShotCapturedFrameCount = actualStackFrameCount
                                            }
                                            val sortedSensorTimestamps = frameSensorTimestamps.sorted()
                                            val sensorIntervalsMs = sortedSensorTimestamps.zipWithNext { first, second ->
                                                (second - first).coerceAtLeast(0L) / 1_000_000.0
                                            }
                                            val intervalMedianMs = sensorIntervalsMs.sorted().let { sorted ->
                                                if (sorted.isEmpty()) -1.0 else sorted[sorted.size / 2]
                                            }
                                            val frameModeForTiming = if (captureUseNightShot) "NightShot" else lunaNovaMode
                                            if (frameSensorTimestamps.isNotEmpty()) {
                                                android.util.Log.i(
                                                    "FUJI_SENSOR_BURST",
                                                    "mode=$frameModeForTiming timestamps=${sortedSensorTimestamps.joinToString(",")} " +
                                                        "intervalsMs=${sensorIntervalsMs.joinToString(",") { "%.2f".format(Locale.US, it) }} " +
                                                        "medianIntervalMs=${"%.2f".format(Locale.US, intervalMedianMs)}"
                                                )
                                                CrashContextDiagnostics.recordUiEvent(
                                                    "SENSOR_BURST mode=$frameModeForTiming count=${frameSensorTimestamps.size} " +
                                                        "medianIntervalMs=${"%.2f".format(Locale.US, intervalMedianMs)} totalElapsedMs=$burstElapsedMs"
                                                )
                                            } else {
                                                android.util.Log.w(
                                                    "FUJI_SENSOR_BURST",
                                                    "mode=$frameModeForTiming no ImageProxy sensor timestamps were returned (RAW+JPEG capture path)"
                                                )
                                            }
                                            if (burstElapsedMs > 1_300L && (captureUseLunaNova || captureUseNightShot)) {
                                                val camWarning = if (captureUseNightShot) {
                                                    "CAM: Night Shot thu ${actualStackFrameCount} khung mất ${burstElapsedMs}ms (>1.3s). " +
                                                        "Kiểm tra SENSOR_TIMESTAMP, thời gian phơi sáng và giới hạn HAL; không thể ép cảm biến vượt thời gian phơi sáng vật lý."
                                                } else {
                                                    "CAM: LunaNova thu ${actualStackFrameCount} khung mất ${burstElapsedMs}ms (>1.3s). " +
                                                        "Kiểm tra SENSOR_TIMESTAMP và giới hạn tốc độ của HAL."
                                                }
                                                android.util.Log.w("FUJI_CAM_WARNING", camWarning)
                                                CaptureDiagnostics.recordWarning(context, camWarning)
                                                CrashContextDiagnostics.recordUiEvent(
                                                    "CAM_WARNING mode=${if (captureUseNightShot) "NightShot" else lunaNovaMode} elapsedMs=$burstElapsedMs targetMs=1300"
                                                )
                                            }
                                            if (captureUseNightShot) {
                                                val achievedFps = frameSensorTimestamps.size * 1000.0 / burstElapsedMs
                                                android.util.Log.i(
                                                    "FUJI_NIGHTSHOT",
                                                    "Collected " + actualStackFrameCount + "/" + maxFrames +
                                                        " frames in " + burstElapsedMs + "ms; approx " +
                                                        "%.1f".format(Locale.US, achievedFps) +
                                                        " FPS; duration=" + captureNightDurationSeconds +
                                                        "s; stoppedForDuration=$stoppedForDuration; bounded in-flight queue=" +
                                                        maxInFlightCaptures
                                                )
                                            }
                                            if (stoppedForStorage) {
                                                android.util.Log.w("FUJI_NIGHTSHOT", "Stopped early to protect free cache storage; processing " + stackedFrames.size + " frames")
                                            }
                                            if (stoppedForBattery) {
                                                android.util.Log.w(
                                                    "FUJI_NIGHTSHOT",
                                                    "Stopped frame submission at critical battery; retainedFrames=" + stackedFrames.size
                                                )
                                            }
                                            if (captureUseNightShot && !deepBurstUsed && stackedFrames.size < maxFrames &&
                                                !stoppedForBattery && !stoppedForStorage && !stoppedForDuration
                                            ) {
                                                android.util.Log.w(
                                                    "FUJI_NIGHTSHOT",
                                                    "Camera/HAL ended the 8 FPS target early: collected " +
                                                        stackedFrames.size + "/" + maxFrames +
                                                        " frames; valid partial Night Shot frames can still be merged"
                                                )
                                            }
                                            // LunaNova keeps its validated full stack requirement.
                                            // Night Shot is duration-based and merges every valid frame
                                            // captured inside its 3/5/10-second window; at least two frames are required.
                                            val minimumFramesRequired = when {
                                                deepBurstUsed -> 2
                                                captureUseNightShot -> 2
                                                captureUseLunaNova -> LunaNovaCapturePolicy.MINIMUM_FRAMES
                                                else -> maxFrames
                                            }
                                            lunaNovaCapturedFrameCount = if (deepBurstUsed) {
                                                deepBurstCapturedFrames
                                            } else {
                                                stackedFrames.size
                                            }
                                            if (closedGraphFailureReason != null &&
                                                stackedFrames.size < minimumFramesRequired &&
                                                (captureUseLunaNova || captureUseNightShot)
                                            ) {
                                                withContext(Dispatchers.Main.immediate) {
                                                    if (!cameraGraphRecoveryRetryUsed && cameraScreenVisible) {
                                                        cameraGraphRecoveryRetryUsed = true
                                                        cameraGraphRecoveryRetryPending = true
                                                        cameraGraphRecoveryRetrySignature =
                                                            "$mode|$lunaNovaMode|$nightShotMode|$rawCaptureMode"
                                                        cameraGraphRecoveryStartGeneration = captureBindGeneration
                                                        captureSetupReady = false
                                                        previewLiveFrameValidated = false
                                                        deepCameraRebindToken++
                                                        CrashContextDiagnostics.recordUiEvent(
                                                            "BURST_CLOSED_GRAPH_REBIND_REQUESTED generation=$captureBindGeneration " +
                                                                "validFrames=${stackedFrames.size} minimum=$minimumFramesRequired " +
                                                                "reason=$closedGraphFailureReason"
                                                        )
                                                    }
                                                }
                                            }
                                            if (captureUseLunaNova) {
                                                val captureStageSummary =
                                                    "mode=" + captureLunaNovaModeLabel +
                                                    "; validFrames=" + stackedFrames.size +
                                                    "; targetFrames=" + maxFrames +
                                                    "; minimumRequired=" + minimumFramesRequired +
                                                    "; captureElapsedMs=" + burstElapsedMs +
                                                    "; AE=" + temporaryAeLockApplied +
                                                    "; AWB=" + temporaryAwbLockApplied +
                                                    "; AF=" + temporaryAfLockApplied
                                                android.util.Log.i("FUJI_LUNANOVA", "CAPTURE_BURST_COMPLETE " + captureStageSummary)
                                                LunaNovaDiagnostics.record(
                                                    context,
                                                    "FRAME_CAPTURE_SUMMARY",
                                                    "mode=" + captureLunaNovaModeLabel +
                                                        "; validFrames=$actualStackFrameCount; targetFrames=$maxFrames; minimumRequired=$minimumFramesRequired; " +
                                                        "captureElapsed=${burstElapsedMs}ms; stoppedForStorage=$stoppedForStorage"
                                                )
                                            }
                                            if (captureUseNightShot && stackedFrames.size < minimumFramesRequired) {
                                                val reason =
                                                    "Night Shot needs at least $minimumFramesRequired valid frames; only ${stackedFrames.size} remained after capture/cache verification."
                                                captureRejectionReason = CaptureRejectionReason.NIGHT_SHOT_FRAME_COUNT
                                                android.util.Log.e("FUJI_NIGHTSHOT", reason)
                                                CaptureDiagnostics.recordWarning(context, reason)
                                                error("NIGHTSHOT_FRAME_COUNT_REJECTED: $reason")
                                            }
                                            if (stackedFrames.size < minimumFramesRequired && captureUseLunaNova) {
                                                lunaNovaFailureReason =
                                                    "Chỉ thu được ${stackedFrames.size}/$minimumFramesRequired khung hình hợp lệ"
                                                android.util.Log.e("FUJI_LUNANOVA", lunaNovaFailureReason!!)
                                                LunaNovaDiagnostics.recordFailure(
                                                    context,
                                                    "FRAME_COUNT_INSUFFICIENT",
                                                    "stage=burst_frame_collection; mode=" + captureLunaNovaModeLabel +
                                                        "; validFrames=${stackedFrames.size}; required=$minimumFramesRequired; reason=${lunaNovaFailureReason}",
                                                    IllegalStateException(lunaNovaFailureReason ?: "Insufficient valid frames")
                                                )
                                            }
                                            if (stackedFrames.size >= minimumFramesRequired) {
                                                withContext(Dispatchers.Main.immediate) {
                                                    multiFrameHoldActive = false
                                                    multiFrameRenderStarted = true
                                                    processingLabel = when {
                                                        captureUseLunaNova ->
                                                            "Luna Nova 1: căn chỉnh và khử nhiễu " + stackedFrames.size + "/5 khung"
                                                        captureUseLunaNova ->
                                                            "Luna Nova 1: căn chỉnh và khử nhiễu " + stackedFrames.size + "/8 khung"
                                                        captureUseLunaNova ->
                                                            "Luna Nova 1: căn chỉnh và khử nhiễu " + stackedFrames.size + "/8 khung"
                                                        captureUseMilkyWayStack ->
                                                            "Night Shot Milky Way: căn chỉnh và gộp " + stackedFrames.size + "/8 khung"
                                                        captureUseNightShot ->
                                                            "Night Shot: căn chỉnh và gộp " + stackedFrames.size + " khung"
                                                        else -> "Multi-frame: căn chỉnh và gộp " + stackedFrames.size + "/5 khung"
                                                    }
                                                    processingProgress = 27
                                                }
                                                val mergeStartedAtMs = SystemClock.elapsedRealtime()
                                                var mergeFailureReason: String? = null
                                                val lastMergeProgressPosted = java.util.concurrent.atomic.AtomicInteger(-1)
                                                fun dispatchMergeProgress(mergeProgress: Int) {
                                                    val boundedProgress = mergeProgress.coerceIn(0, 100)
                                                    var previousProgress = lastMergeProgressPosted.get()
                                                    var shouldDispatchProgress = false
                                                    while (
                                                        boundedProgress > previousProgress &&
                                                        (boundedProgress == 100 || boundedProgress - previousProgress >= 2) &&
                                                        !shouldDispatchProgress
                                                    ) {
                                                        shouldDispatchProgress = lastMergeProgressPosted.compareAndSet(
                                                            previousProgress,
                                                            boundedProgress
                                                        )
                                                        if (!shouldDispatchProgress) previousProgress = lastMergeProgressPosted.get()
                                                    }
                                                    if (shouldDispatchProgress) {
                                                        mainExecutor.execute {
                                                            processingLabel = when {
                                                                captureUseLunaNova && boundedProgress >= 90 ->
                                                                    "Luna Nova 1 · ONNX tái tạo chi tiết và khử nhiễu"
                                                                captureUseLunaNova ->
                                                                    "Luna Nova 1 · căn chỉnh và ghép ${stackedFrames.size}/8 khung"
                                                                captureUseNightShot && boundedProgress >= 90 ->
                                                                    "Night Shot · ONNX tái tạo chi tiết và khử nhiễu"
                                                                captureUseNightShot ->
                                                                    "Night Shot · căn khung và fusion nhiều ảnh"
                                                                else -> "Multi-frame · đang ghép"
                                                            }
                                                            processingProgress = maxOf(
                                                                processingProgress,
                                                                (27 + boundedProgress * 0.55f).toInt().coerceIn(27, 82)
                                                            )
                                                        }
                                                    }
                                                }

                                                nightShotMerged = if (captureUseLunaNova) {
                                                    try {
                                                        withContext(Dispatchers.Default) {
                                                            LunaNovaCaptureProcessor.mergeFramesIntoUri(
                                                                context = context,
                                                                frames = stackedFrames,
                                                                target = saved,
                                                                thermalStatus = thermalStatusState.value,
                                                                onProgress = ::dispatchMergeProgress
                                                            )
                                                        }
                                                    } catch (failure: kotlinx.coroutines.CancellationException) {
                                                        throw failure
                                                    } catch (failure: Throwable) {
                                                        mergeFailureReason = failure.message ?: failure.javaClass.simpleName
                                                        lunaNovaFailureReason = mergeFailureReason
                                                        LunaNovaDiagnostics.recordFailure(
                                                            context,
                                                            "NATIVE_MERGE_FAILED",
                                                            "stage=native_fusion; mode=$captureLunaNovaModeLabel; frames=${stackedFrames.size}; reason=$mergeFailureReason",
                                                            failure
                                                        )
                                                        android.util.Log.e(
                                                            "FUJI_LUNANOVA",
                                                            "Native Luna Nova 1 merge failed; no legacy fallback is allowed.",
                                                            failure
                                                        )
                                                        false
                                                    }
                                                } else {
                                                    withContext(Dispatchers.Default) {
                                                        NightShotProcessor.mergeFramesIntoUri(
                                                            context,
                                                            stackedFrames,
                                                            saved,
                                                            if (captureUseMilkyWayStack) {
                                                                NightShotProcessor.MergeMode.MILKY_WAY_STACK
                                                            } else {
                                                                NightShotProcessor.MergeMode.NIGHT_SHOT
                                                            },
                                                            onFailure = { reason, failure ->
                                                                mergeFailureReason = reason
                                                                android.util.Log.e("FUJI_NIGHTSHOT", "Night Shot/Milky Way merge failed: $reason", failure)
                                                            },
                                                            onProgress = ::dispatchMergeProgress
                                                        )
                                                    }
                                                }
                                                if (captureUseNightShot && (!nightShotMerged || mergeFailureReason != null)) {
                                                    val reason = mergeFailureReason
                                                        ?: "Luna Nova 1 merge returned false without a failure detail."
                                                    captureRejectionReason = CaptureRejectionReason.NIGHT_SHOT_MERGE
                                                    CaptureDiagnostics.recordWarning(context, "Night Shot merge failed: $reason")
                                                    error("NIGHTSHOT_MERGE_FAILED: $reason")
                                                }
                                                if (captureUseLunaNova && mergeFailureReason != null) {
                                                    lunaNovaFailureReason = mergeFailureReason
                                                }
                                                mergeDurationMs = SystemClock.elapsedRealtime() - mergeStartedAtMs
                                                if (captureUseLunaNova) {
                                                    captureStageDurationMs = burstElapsedMs
                                                    recordStageDimensions("Sau ghép")
                                                }
                                                if (!nightShotMerged && captureUseLunaNova) {
                                                    val failure = lunaNovaFailureReason
                                                        ?: "Selected LunaNova model returned no successful output"
                                                    lunaNovaFailureReason = failure
                                                    LunaNovaDiagnostics.recordFailure(
                                                        context,
                                                        "MODEL_FAILED_NO_DOWNGRADE",
                                                        "stage=model_selection_and_merge_validation; selectedMode=$lunaNovaMode; validFrames=${stackedFrames.size}; reason=$failure",
                                                        IllegalStateException(failure)
                                                    )
                                                    android.util.Log.e(
                                                        "FUJI_LUNANOVA",
                                                        "Selected model failed; no lower-quality model was substituted. mode=$lunaNovaMode reason=$failure"
                                                    )
                                                }                                            }
                                            android.util.Log.i(
                                                "FUJI_FRAME_STACK",
                                                "mode=" + (when {
                                                    captureUseLunaNova -> "LunaNova-1"
                                                    captureUseLunaNova -> "LunaNova-1"
                                                    captureUseLunaNova -> "LunaNova-1"
                                                    captureUseNightShot -> "NightShotMode-" + captureNightDurationSeconds + "s"
                                                    captureUseMilkyWayStack -> "MilkyWay-8"
                                                    captureUseUhdPlusAlgorithm -> "UHD+"
                                                    captureUseUhdAlgorithm -> "UHD"
                                                    else -> "FHD"
                                                }) + " actualFrames=" + stackedFrames.size
                                            )
                                        }
                                        if (captureUseLunaNova && !nightShotMerged && lunaNovaFailureReason == null) {
                                            lunaNovaFailureReason = "Could not copy the first captured JPEG into the processing cache"
                                        }
                                    } finally {
                                        releaseStackCaptureLocks()
                                        bufferedFrames.clear()
                                        acceptedFrameFiles.forEach { (_, frameFile) -> runCatching { frameFile.delete() } }
                                        stackedFrames.forEach { runCatching { it.delete() } }
                                        withContext(Dispatchers.Main) {
                                            if (captureUseNightShot) nightShotCaptureInProgress = false
                                            if (captureUseLunaNova || captureUseNightShot) {
                                                // Frame acquisition has ended; merge/render now runs in the background.
                                                multiFrameHoldActive = false
                                                multiFrameRenderStarted = true
                                            }
                                        }
                                    }
                                }
                                if (captureUseNightShot && !nightShotMerged && !captureNightShotExtension) {
                                    captureRejectionReason = CaptureRejectionReason.NIGHT_SHOT_MERGE
                                    CrashContextDiagnostics.recordUiEvent(
                                        "NIGHTSHOT_REJECTED reason=incomplete_stack no_gallery_publish=true"
                                    )
                                    error("Night Shot không ghép đủ khung hình; ảnh chưa được lưu. Hãy chụp lại.")
                                }
                                withContext(Dispatchers.Main) { processingProgress = maxOf(processingProgress, 30) }
                                val orientationNormalized = if (captureIsUltraHdr) {
                                    // CameraX has already written the capture rotation. Do not
                                    // decode/recompress JPEG_R: Bitmap JPEG export discards the gain map.
                                    true
                                } else withContext(Dispatchers.IO) {
                                    runCatching {
                                        normalizeCapturedImage(
                                            context,
                                            saved,
                                            captureRotationDegrees,
                                            expectedOrientationAspectRatio,
                                            forceCameraXWhenMetadataNeutral = !nightShotMerged
                                        )
                                    }.onFailure {
                                        android.util.Log.e("FUJI_ORIENTATION", "Capture normalization failed", it)
                                    }.getOrDefault(false)
                                }
                                if (!orientationNormalized) {
                                    captureRejectionReason = CaptureRejectionReason.ORIENTATION_VERIFICATION
                                    rejectedOutputDimensions = withContext(Dispatchers.IO) {
                                        CaptureDiagnostics.readImageDimensions(context, saved)
                                    }
                                    val reason = "Không xác minh được pixel/EXIF sau chuẩn hóa hướng ảnh; từ chối xuất ảnh để tránh lưu nội dung xoay sai."
                                    CaptureDiagnostics.recordWarning(context, reason)
                                    CrashContextDiagnostics.recordUiEvent(
                                        "CAPTURE_ORIENTATION_REJECTED rotation=$captureRotation degrees=$captureRotationDegrees " +
                                            "expectedWidthOverHeight=$expectedOrientationAspectRatio"
                                    )
                                    error(reason)
                                }
                                withContext(Dispatchers.Main) { processingProgress = maxOf(processingProgress, 35) }
                                // Luna Nova 1 succeeds only after its native eight-frame processor returns a valid JPEG.
                                val multiFrameMerged =
                                    (captureUseLunaNova || captureUseNightShot) && nightShotMerged
                                val strictHighResolutionModelSelected =
                                    captureUseLunaNova || captureUseNightShot
                                if (strictHighResolutionModelSelected &&
                                    !multiFrameMerged
                                ) {
                                    captureRejectionReason = CaptureRejectionReason.SELECTED_MODEL
                                    rejectedOutputDimensions = withContext(Dispatchers.IO) {
                                        CaptureDiagnostics.readImageDimensions(context, saved)
                                    }
                                    lunaNovaFailureReason =
                                        "Luna Nova 1 không hoàn tất; không có fallback sang bộ xử lý khác."
                                    LunaNovaDiagnostics.recordFailure(
                                        context,
                                        "SELECTED_MODEL_REJECTED",
                                        "stage=merged_output_validation; mode=$captureLunaNovaModeLabel; merged=$nightShotMerged; " +
                                            "reason=$lunaNovaFailureReason; rejection=$captureRejectionReason",
                                        IllegalStateException(lunaNovaFailureReason ?: "Selected model output was rejected")
                                    )
                                    error("LUNANOVA_SELECTED_MODEL_REJECTED: $lunaNovaFailureReason")
                                }
                                if (captureUseLunaNova) {
                                    LunaNovaDiagnostics.record(
                                        context,
                                        if (multiFrameMerged) "CAPTURE_PROCESSING_COMPLETE" else "CAPTURE_PROCESSING_INCOMPLETE",
                                        "mode=" + captureLunaNovaModeLabel +
                                            "; validFrames=$lunaNovaCapturedFrameCount; " +
                                            "merged=$nightShotMerged; reason=${lunaNovaFailureReason ?: "none"}"
                                    )
                                }
                                withContext(Dispatchers.Main) {
                                    if (captureUseLunaNova || captureUseNightShot) {
                                        multiFrameHoldActive = false
                                        multiFrameRenderStarted = true
                                    }
                                    processingLabel = when {
                                        captureUseLunaNova && multiFrameMerged ->
                                            "Luna Nova 1 · đang hoàn thiện JPEG 60MP"
                                        captureUseNightShot && nightShotMerged ->
                                            "Night Shot · đang hoàn thiện ảnh ghép"
                                        captureUseLunaNova ->
                                            "Luna Nova 1 không hoàn tất; ảnh bị từ chối: " +
                                                (lunaNovaFailureReason ?: "native merge failed")
                                        else -> "Đang hoàn tất ảnh"
                                    }
                                    processingProgress = if (multiFrameRenderStarted) {
                                        maxOf(processingProgress, 83)
                                    } else {
                                        maxOf(processingProgress, 60)
                                    }
                                    processingEtaSeconds = -1
                                }
                                // Software HDR is intentionally absent from the capture pipeline.
                                val softwareHdrApplied = false
                                if (captureUseDeviceProcessing) {
                                    withContext(Dispatchers.Main) {
                                        processingLabel = "Xử lý ảnh gốc thiết bị · tối ưu tông sáng và chi tiết"
                                        processingProgress = maxOf(processingProgress, 67)
                                    }
                                }
                                val deviceProcessingApplied = if (captureUseDeviceProcessing) {
                                    withContext(Dispatchers.IO) {
                                        runCatching {
                                            applySoftwarePhotoEnhancement(
                                                context,
                                                saved,
                                                softwareHdr = false,
                                                uhdSharpening = true
                                            )
                                        }.onFailure {
                                            android.util.Log.e(
                                                "FUJI_NATIVE_IMAGE",
                                                "Device image enhancement pass failed; the original JPEG is retained",
                                                it
                                            )
                                        }.getOrDefault(false)
                                    }
                                } else false
                                if (captureUseDeviceProcessing) {
                                    android.util.Log.i(
                                        "FUJI_NATIVE_IMAGE",
                                        "Post-capture device enhancement applied=$deviceProcessingApplied"
                                    )
                                }
                                val digitalZoomResult = if (
                                    !captureIsUltraHdr &&
                                    !captureRawOnly &&
                                    captureDigitalCropRatio > 1.001f
                                ) {
                                    withContext(Dispatchers.Main) {
                                        processingProgress = maxOf(processingProgress, 72)
                                        processingLabel = context.getString(R.string.digital_zoom_processing)
                                    }
                                    withContext(Dispatchers.IO) {
                                        DigitalZoomProcessor.applyLanczosCropToUri(
                                            context = context,
                                            uri = saved,
                                            digitalCropRatio = captureDigitalCropRatio
                                        )
                                    }
                                } else null
                                val digitalZoomApplied = digitalZoomResult != null
                                if (captureDigitalCropRatio > 1.001f && !digitalZoomApplied) {
                                    android.util.Log.e(
                                        "FUJI_DIGITAL_ZOOM",
                                        "Requested total zoom=$captureRequestedZoomRatio but photo crop failed; " +
                                            "camera-only JPEG is retained and must not be labeled DIGITAL"
                                    )
                                }

                                val selectedLookForCapture = captureFilterPreset
                                // Freeze the shutter-time look ID instead of re-reading mutable preferences.
                                val lookRequested = !captureIsUltraHdr && !captureRawOnly &&
                                    !selectedLookForCapture.equals("None", ignoreCase = true)
                                // Stamp/filter the merged working-resolution JPEG before large resampling.
                                // The resize path remaps the verification rectangle so the finalizer can
                                // verify the stored watermark without decoding another huge output bitmap.
                                val highResolutionNova = captureUseLunaNova
                                val novaTilePreflightNeeded = captureUseLunaNova && multiFrameMerged && !captureIsUltraHdr
                                val nightShotTilePreflightNeeded = captureUseNightShot && nightShotMerged && !captureIsUltraHdr
                                val finalCanvasPreflightNeeded = novaTilePreflightNeeded || nightShotTilePreflightNeeded
                                val selectedFramePreflightCropRequired =
                                    finalCanvasPreflightNeeded &&
                                        WatermarkPreferences.isEnabled(appPrefs) &&
                                        ratioIdx != 1
                                var selectedFramePreflightCropFailure: String? = null
                                val selectedFramePreflightCropReady =
                                    if (selectedFramePreflightCropRequired) {
                                        val cropResult = withContext(Dispatchers.IO) {
                                            runCatching {
                                                PhotoOutputResolution.applyAspectRatio(
                                                    context,
                                                    saved,
                                                    outputHeightOverWidth
                                                )
                                            }
                                        }
                                        cropResult.onFailure {
                                            selectedFramePreflightCropFailure =
                                                it.message?.takeIf(String::isNotBlank)
                                                    ?: it.javaClass.simpleName
                                        }
                                        if (cropResult.getOrNull() == null) {
                                            selectedFramePreflightCropFailure =
                                                selectedFramePreflightCropFailure
                                                    ?: "PhotoOutputResolution không tạo được crop gốc cho khung đã chọn."
                                            false
                                        } else {
                                            android.util.Log.i(
                                                "FUJI_OUTPUT",
                                                "FRAME_CROP_BEFORE_WATERMARK ratioIndex=$ratioIdx " +
                                                    "heightOverWidth=$outputHeightOverWidth"
                                            )
                                            true
                                        }
                                    } else {
                                        true
                                    }
                                if (!selectedFramePreflightCropReady) {
                                    lunaNovaFailureReason =
                                        "Không thể cắt khung ảnh đã chọn trước khi đóng watermark: " +
                                            selectedFramePreflightCropFailure
                                    CaptureDiagnostics.recordWarning(context, lunaNovaFailureReason!!)
                                    android.util.Log.e("FUJI_OUTPUT", lunaNovaFailureReason!!)
                                } else if (captureUseLunaNova) {
                                    recordStageDimensions("Sau cắt tỷ lệ")
                                }
                                var filterCommittedDuringPreflight = false
                                val novaTilePreflightReady =
                                    if (finalCanvasPreflightNeeded && selectedFramePreflightCropReady) {
                                    val preflightStartedAtMs = SystemClock.elapsedRealtime()
                                    var preflightFailureReason: String? = null
                                    val preflightReady = withContext(Dispatchers.IO) {
                                        runCatching {
                                            WatermarkFinalizer.ensure(
                                                context = context,
                                                uri = saved,
                                                focal = focal,
                                                aperture = aperture,
                                                shutter = shutterLabel,
                                                iso = if (actualIso > 0) actualIso.toString() else "AUTO",
                                                captureTimestampMillis = captureTimestampMillis,
                                            filterPresetOverride = captureFilterPreset,
                                                onStageDuration = { stage, duration ->
                                                    recordStageDuration(stage, duration)
                                                },
                                                applyFilter = lookRequested,
                                                onFilterCommitted = { committed ->
                                                    if (committed) filterCommittedDuringPreflight = true
                                                },
                                                requirePhotoContentRect = watermarkExpectedForCapture
                                            )
                                        }.onFailure {
                                            val reason = it.message?.takeIf { detail -> detail.isNotBlank() }
                                                ?: it.javaClass.simpleName
                                            preflightFailureReason =
                                                "Chuẩn bị ảnh ghép trước tile thất bại: $reason"
                                            CaptureDiagnostics.recordWarning(context, preflightFailureReason!!)
                                        }.getOrDefault(false)
                                    }
                                    exportStageDurations["Final canvas preflight"] =
                                        SystemClock.elapsedRealtime() - preflightStartedAtMs
                                    if (preflightFailureReason != null) {
                                        lunaNovaFailureReason = preflightFailureReason
                                    } else if (!preflightReady) {
                                        lunaNovaFailureReason =
                                            lunaNovaFailureReason
                                                ?: "Không xác minh được ảnh ghép trước khi nâng tile."
                                        CaptureDiagnostics.recordWarning(context, lunaNovaFailureReason!!)
                                    }
                                    preflightReady
                                } else {
                                    false
                                }
                                watermarkVerifiedForCapture =
                                    watermarkExpectedForCapture && novaTilePreflightReady
                                if (captureUseLunaNova) {
                                    recordStageDimensions("Sau look/watermark preflight")
                                }
                                // Filter commitment is independent from watermark/preflight success:
                                // ImageSink may have published filtered pixels before watermark pixel
                                // verification reports failure. Never apply that LUT a second time.
                                val finalCanvasLookPreApplied =
                                    finalCanvasPreflightNeeded && lookRequested && filterCommittedDuringPreflight
                                android.util.Log.i(
                                    "FUJI_FILTER",
                                    "MERGED_FILTER_PREFLIGHT requested=$lookRequested committed=$filterCommittedDuringPreflight " +
                                        "preflightReady=$novaTilePreflightReady finalizerWillApply=" +
                                        shouldApplyCameraLookInFinalizer(lookRequested, finalCanvasLookPreApplied)
                                )
                                val finalCanvasStamped = finalCanvasPreflightNeeded &&
                                    novaTilePreflightReady && WatermarkPreferences.isEnabled(appPrefs)

                                withContext(Dispatchers.Main) { processingProgress = maxOf(processingProgress, 72) }

                                val outputResolutionStartedAtMs = SystemClock.elapsedRealtime()
                                val outputResolutionResult = if (
                                    !captureIsUltraHdr &&
                                    !captureRawOnly
                                ) {
                                                            val requestedMp = when {
                                        captureUseLunaNova && multiFrameMerged -> LunaNovaCapturePolicy.OUTPUT_PIXELS
                                        captureUseNightShot && nightShotMerged -> Tuning.NIGHT_SHOT_OUTPUT_PIXELS
                                        else -> null
                                    }
                                    val failureReasonBeforeOutput = lunaNovaFailureReason
                                    withContext(Dispatchers.Main) {
                                        processingLabel = if (requestedMp != null) {
                                            "Đang xuất ảnh ${requestedMp / 1_000_000L}MP bằng bộ mã hóa tile"
                                        } else {
                                            "Đang giữ trọn khung ảnh theo tỷ lệ đã chọn"
                                        }
                                        processingProgress = 84
                                        processingEtaSeconds = -1
                                    }
                                    val outputResolutionOutcome = withContext(Dispatchers.IO) {
                                        var outputFailureReason: String? = null
                                        val result = runCatching {
                                            val tilePreflightRequired = (captureUseLunaNova || captureUseNightShot) && multiFrameMerged
                                            if (!shouldProceedWithTileExport(
                                                    tilePreflightRequired = tilePreflightRequired,
                                                    preflightVerified = novaTilePreflightReady
                                                )
                                            ) {
                                                error(
                                                    "High-resolution tile output stopped because the merged JPEG " +
                                                        "could not be verified with its selected look/watermark: " +
                                                        (failureReasonBeforeOutput ?: "preflight verification failed")
                                                )
                                            }
                                            if (requestedMp != null) {
                                                val tileResampler = JpegTileResampler.LANCZOS3
                                                val tileModeLabel = when {
                                                    captureUseLunaNova -> "Luna Nova 1 · 60MP"
                                                    captureUseNightShot -> "Night Shot"
                                                    else -> null
                                                }
                                                PhotoOutputResolution.interpolateToMp(
                                                    context, saved, requestedMp,
                                                    targetHeightOverWidth = if (finalCanvasStamped) null else outputHeightOverWidth,
                                                    adaptiveMinimumPixels = null,
                                                    useNativeTileEncoder = captureUseNightShot || captureUseLunaNova,
                                                    tileModeLabel = tileModeLabel,
                                                    tileResampler = tileResampler,
                                                    requireNativePhotoPixels = captureUseLunaNova,
                                                onStageDuration = { stage, duration ->
                                                    recordStageDuration(stage, duration)
                                                }
                                                )
                                            } else {
                                                PhotoOutputResolution.applyAspectRatio(
                                                    context,
                                                    saved,
                                                    outputHeightOverWidth
                                                )
                                            }
                                        }.onFailure {
                                            val reason = it.message?.takeIf { detail -> detail.isNotBlank() }
                                                ?: it.javaClass.simpleName
                                            if (captureUseLunaNova ||
                                                captureUseNightShot || captureUseLunaNova
                                            ) {
                                                outputFailureReason = reason
                                                CaptureDiagnostics.recordWarning(
                                                    context,
                                                    "$captureLunaNovaModeLabel high-resolution tile export failed: $reason"
                                                )
                                            }
                                            android.util.Log.e(
                                                "FUJI_OUTPUT",
                                                "Final aspect-ratio/MP output failed; original retained: $reason",
                                                it
                                            )
                                        }.getOrNull()
                                        result to outputFailureReason
                                    }
                                    val result = outputResolutionOutcome.first
                                    if (outputResolutionOutcome.second != null) {
                                        lunaNovaFailureReason = outputResolutionOutcome.second
                                    }
                                    result
                                } else null
                                outputResolutionDurationMs = SystemClock.elapsedRealtime() - outputResolutionStartedAtMs
                                if (captureUseLunaNova && outputResolutionResult != null) {
                                    recordStageDimensions("Sau nâng tile")
                                }
                                val outputResolutionApplied = outputResolutionResult != null
                                if (strictHighResolutionModelSelected && !outputResolutionApplied) {
                                    rejectedOutputDimensions = withContext(Dispatchers.IO) {
                                        CaptureDiagnostics.readImageDimensions(context, saved)
                                    }
                                    val preflightRejected = !novaTilePreflightReady
                                    captureRejectionReason = if (preflightRejected) {
                                        CaptureRejectionReason.OUTPUT_PREFLIGHT
                                    } else {
                                        CaptureRejectionReason.OUTPUT_PROCESSING
                                    }
                                    lunaNovaFailureReason = if (preflightRejected) {
                                        "Ảnh ghép chưa vượt qua xác minh bộ lọc/watermark trước khi nâng $captureLunaNovaModeLabel; không được chạy tile hoặc lưu ảnh chưa xác minh."
                                    } else {
                                        "Không hoàn tất bước nâng/xuất JPEG của $captureLunaNovaModeLabel; ảnh nguồn chưa đạt điều kiện đầu ra nên không được lưu."
                                    }
                                    LunaNovaDiagnostics.recordFailure(
                                        context,
                                        if (preflightRejected) "OUTPUT_PREFLIGHT_REJECTED" else "OUTPUT_PROCESSING_FAILED",
                                        "stage=high_resolution_output_preflight_or_processing; mode=$captureLunaNovaModeLabel; " +
                                            "preflightVerified=$novaTilePreflightReady; dimensions=${rejectedOutputDimensions.first}x${rejectedOutputDimensions.second}; " +
                                            "reason=$lunaNovaFailureReason",
                                        IllegalStateException(lunaNovaFailureReason ?: "Output preflight or processing failed")
                                    )
                                    error(
                                        (if (preflightRejected) "LUNANOVA_PREFLIGHT_REJECTED: "
                                        else "LUNANOVA_OUTPUT_PROCESSING_REJECTED: ") + lunaNovaFailureReason
                                    )
                                }
                                if (captureUseLunaNova || captureUseNightShot) {
                                    val actualPixels = outputResolutionResult?.actualPixels ?: runCatching {
                                        val dimensions = CaptureDiagnostics.readImageDimensions(context, saved)
                                        dimensions.first.toLong() * dimensions.second.toLong()
                                    }.getOrDefault(0L)
                                    val requestedPixels = if (captureUseLunaNova) LunaNovaCapturePolicy.OUTPUT_PIXELS else Tuning.NIGHT_SHOT_OUTPUT_PIXELS
                                    val outputDetails = "cameraMode=$mode; merged=$nightShotMerged; " +
                                        "requestedPixels=$requestedPixels; minimumAcceptedPixels=${requestedPixels * 990L / 1000L}; " +
                                        "actualPixels=$actualPixels; " +
                                        "memoryAdaptive=${outputResolutionResult != null && !outputResolutionResult.reachedRequestedSize}; " +
                                        "outputSizeApplied=$outputResolutionApplied"
                                    android.util.Log.i("FUJI_MULTIFRAME_OUTPUT", "OUTPUT_RESULT $outputDetails")
                                    LunaNovaDiagnostics.record(context, "MULTIFRAME_OUTPUT", outputDetails)
                                }

                                // Verify watermark after resampling; finalization renders only when
                                // the working-resolution preflight was not used.
                                withContext(Dispatchers.Main) {
                                    processingProgress = maxOf(processingProgress, 90)
                                    processingLabel = "Đang xác minh watermark ở độ phân giải cuối"
                                    processingEtaSeconds = -1
                                }
                                val watermarkStartedAtMs = SystemClock.elapsedRealtime()
                                val stamped = if (captureIsUltraHdr) false else withContext(Dispatchers.IO) {
                                    runCatching {
                                        WatermarkFinalizer.ensure(
                                            context, saved, focal, aperture, shutterLabel,
                                            if (actualIso > 0) actualIso.toString() else "AUTO",
                                            onStageDuration = { stage, duration -> recordStageDuration(stage, duration) },
                                            captureTimestampMillis = captureTimestampMillis,
                                            filterPresetOverride = captureFilterPreset,
                                            applyFilter = shouldApplyCameraLookInFinalizer(
                                                 lookRequestedAtCapture = lookRequested,
                                                 filterCommittedDuringPreflight = finalCanvasLookPreApplied
                                             ),
                                             requirePhotoContentRect = watermarkExpectedForCapture &&
                                                 (captureUseLunaNova || captureUseNightShot)
                                        )
                                    }.onFailure {
                                        android.util.Log.e("FUJI_WATERMARK", "Final watermark verification failed", it)
                                    }.getOrDefault(false)
                                }
                                watermarkDurationMs = SystemClock.elapsedRealtime() - watermarkStartedAtMs
                                if (watermarkExpectedForCapture) {
                                    watermarkVerifiedForCapture = stamped
                                }
                                if (captureUseLunaNova && stamped) {
                                    recordStageDimensions("JPEG cuối đã xác minh")
                                }
                                val lookApplied = lookRequested && stamped
                                CrashContextDiagnostics.recordUiEvent(
                                    "FILTER_EXPORT requested=$lookRequested applied=$lookApplied durationMs=${exportStageDurations["Bộ lọc"] ?: -1L} method=WatermarkStage"
                                )
                                if (lookRequested && !lookApplied) {
                                    captureFilterExportFailed = true
                                    val failure = "Selected film look $captureFilterPreset was not committed to the final JPEG."
                                    CaptureDiagnostics.recordWarning(context, failure)
                                    android.util.Log.e("FUJI_FILTER", failure)
                                    error("FILTER_EXPORT_REJECTED: $failure")
                                }
                                if (lookRequested && lookApplied) captureFilterExportFailed = false
                                if (!captureIsUltraHdr && !stamped) {
                                    error("FINAL_IMAGE_EXPORT_REJECTED: watermark/filter finalizer did not verify output.")
                                }

                                if (captureUseLunaNova && !multiFrameMerged) {
                                    captureRejectionReason = CaptureRejectionReason.SELECTED_MODEL
                                    CrashContextDiagnostics.recordUiEvent(
                                        "LUNANOVA_REJECTED reason=model_not_applied no_gallery_publish=true"
                                    )
                                    error("LunaNova không hoàn tất đúng model đã chọn; ảnh đã bị hủy và không được lưu.")
                                }

                                val metadataPublished = withContext(Dispatchers.IO) {
                                    runCatching {
                                        if (captureIsUltraHdr) publishUltraHdrCapture(context, saved)
                                        else finalizeCapturedImageMetadata(context, saved)
                                    }.onFailure {
                                        android.util.Log.e("FUJI_ORIENTATION", "Final metadata publication failed", it)
                                    }.getOrDefault(false)
                                }
                                check(metadataPublished) {
                                    "Final photo metadata validation failed; the MediaStore row remains pending."
                                }
                                if (!captureIsUltraHdr) {
                                    val published = withContext(Dispatchers.IO) {
                                        runCatching {
                                            context.contentResolver.update(
                                                saved,
                                                ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) },
                                                null,
                                                null
                                            ) > 0
                                        }.onFailure {
                                            android.util.Log.e("FUJI_CAPTURE", "Final filtered JPEG could not be published", it)
                                        }.getOrDefault(false)
                                    }
                                    check(published) {
                                        "Final filtered JPEG passed pixel processing but MediaStore did not publish it."
                                    }
                                }
                                val finalJpegDimensionsFromHeader = withContext(Dispatchers.IO) {
                                    CaptureDiagnostics.readImageDimensions(context, saved)
                                }
                                val finalJpegPixelsFromHeader =
                                    finalJpegDimensionsFromHeader.first.toLong() * finalJpegDimensionsFromHeader.second.toLong()
                                val finalPhotoContentPixelsFromExif = withContext(Dispatchers.IO) {
                                    PhotoOutputResolution.readWatermarkedPhotoContentPixels(context, saved)
                                }
                                // Luna Nova 1 targets 60MP photographed pixels; Night Shot has a separate output contract.
                                // The separately stored canvas may be larger because a watermark adds
                                // a real footer/border; it must not consume the model's photo-pixel budget.
                                val finalPhotoPixels =
                                    finalPhotoContentPixelsFromExif ?: finalJpegPixelsFromHeader
                                val requestedNovaPixels = when {
                                    captureUseLunaNova && multiFrameMerged -> LunaNovaCapturePolicy.OUTPUT_PIXELS
                                    captureUseNightShot && multiFrameMerged -> Tuning.NIGHT_SHOT_OUTPUT_PIXELS
                                    else -> null
                                }
                                if (requestedNovaPixels != null && multiFrameMerged) {
                                    val withinOnePercent = isWithinRequestedPixelTolerance(
                                        finalPhotoPixels,
                                        requestedNovaPixels,
                                        tolerancePercent = 1
                                    )
                                    val report = "mode=$captureLunaNovaModeLabel; requestedPhotoPixels=$requestedNovaPixels; " +
                                        "actualPhotoPixels=$finalPhotoPixels; " +
                                        "actualPhotoMP=${"%.3f".format(Locale.US, finalPhotoPixels / 1_000_000.0)}; " +
                                        "canvasPixels=$finalJpegPixelsFromHeader; " +
                                        "canvasMP=${"%.3f".format(Locale.US, finalJpegPixelsFromHeader / 1_000_000.0)}; " +
                                        "width=${finalJpegDimensionsFromHeader.first}; height=${finalJpegDimensionsFromHeader.second}; " +
                                        "photoRectFromExif=${finalPhotoContentPixelsFromExif != null}; " +
                                        "withinOnePercent=$withinOnePercent; source=stored JPEG header+EXIF photo rectangle"
                                    android.util.Log.i("FUJI_LUNANOVA_MP", "FINAL_JPEG_MP $report")
                                    LunaNovaDiagnostics.record(context, "FINAL_JPEG_MP", report)
                                    if (!withinOnePercent) {
                                        captureRejectionReason = CaptureRejectionReason.FINAL_PIXEL_COUNT
                                        rejectedOutputDimensions = finalJpegDimensionsFromHeader
                                        lunaNovaFailureReason =
                                            "Vùng ảnh chụp thực ${"%.3f".format(Locale.US, finalPhotoPixels / 1_000_000.0)}MP " +
                                            "(canvas ${"%.3f".format(Locale.US, finalJpegPixelsFromHeader / 1_000_000.0)}MP) lệch quá ±1% " +
                                            "so với mục tiêu ${requestedNovaPixels / 1_000_000L}MP."
                                        error("LUNANOVA_FINAL_JPEG_MP_REJECTED: $lunaNovaFailureReason")
                                    }
                                }
                                val diagnosticDimensions = finalJpegDimensionsFromHeader
                                val runtimeForDiagnostics = Runtime.getRuntime()
                                val sampledUsedHeapBytes = (runtimeForDiagnostics.totalMemory() -
                                    runtimeForDiagnostics.freeMemory()).coerceAtLeast(0L)
                                val watermarkWasRequested = WatermarkPreferences.isEnabled(appPrefs)
                                val watermarkExpectedForThisCapture = watermarkWasRequested && !captureIsUltraHdr
                                val diagnosticMode = when {
                                    captureUseLunaNova -> "Luna Nova 1"
                                    captureUseNightShot -> "Night Shot"
                                    mode == "Pro" -> "Pro"
                                    else -> "Thường"
                                }
                                CaptureDiagnostics.record(
                                    context,
                                    CaptureDiagnosticEntry(
                                        timestamp = captureTimestampMillis,
                                        mode = diagnosticMode,
                                        filter = appPrefs.getString("selected_filter", "Không") ?: "Không",
                                        watermarkEnabled = watermarkExpectedForThisCapture,
                                        watermarkPrinted = watermarkExpectedForThisCapture && stamped && !captureIsUltraHdr,
                                        outputWidth = diagnosticDimensions.first,
                                        outputHeight = diagnosticDimensions.second,
                                        stageTimesMs = mapOf(
                                            "Chụp" to captureStageDurationMs,
                                            "Ghép" to mergeDurationMs,
                                            "Nâng" to (exportStageDurations["Nâng"] ?: outputResolutionDurationMs),
                                            "Bộ lọc" to (exportStageDurations["Bộ lọc"] ?: -1L),
                                            "Watermark" to (exportStageDurations["Watermark"] ?: watermarkDurationMs),
                                            "Mã hóa" to (exportStageDurations["Mã hóa"] ?: -1L),
                                            "Ghi file" to (exportStageDurations["Ghi file"] ?: -1L)
                                        ),
                                        peakMemoryBytes = maxOf(sampledUsedHeapBytes, CaptureDiagnostics.peakMemoryBytes()),
                                        aeLocked = aeLockedAtCapture,
                                        afLocked = afLockedAtCapture,
                                        hudRecompositions = (UiRecompositionCounters.hudCompositionCount() - hudRecompositionsAtCapture).coerceAtLeast(0L),
zoomRecompositions = (UiRecompositionCounters.zoomCompositionCount() - zoomRecompositionsAtCapture).coerceAtLeast(0L),
droppedFrameReports = (CameraFrameMetricsDiagnostics.totalDroppedCallbackReportCount() - droppedFrameReportsAtCapture).coerceAtLeast(0L),
                                        errorMessage = if (captureUseLunaNova && !multiFrameMerged) {
                                            "LunaNova dừng: " + (lunaNovaFailureReason ?: "Không hoàn tất ghép ảnh")
                                        } else null,
                                        stageDimensions = stageDimensions.toMap()
                                    )
                                )
                                val digitalXmpPublished = if (digitalZoomApplied) {
                                    withContext(Dispatchers.IO) {
                                        runCatching {
                                            DigitalZoomXmpWriter.writeDigitalZoom(
                                                context = context,
                                                uri = saved,
                                                requestedZoomRatio = captureRequestedZoomRatio,
                                                cameraControlZoomRatio = captureActualCameraZoomRatio,
                                                digitalCropRatio = captureDigitalCropRatio
                                            )
                                        }.onFailure {
                                            android.util.Log.e("FUJI_DIGITAL_ZOOM", "Could not write digital zoom XMP", it)
                                        }.getOrDefault(false)
                                    }
                                } else false
                                // Normalization runs before image looks and watermark drawing.
                                // No later rotation is allowed to move the frame away from the
                                // final upright pixel coordinate system.
                                val orientationLabelFixed = orientationNormalized && metadataPublished
                                val inspectorNovaStatus = when {
                                    captureUseLunaNova && multiFrameMerged ->
                                        "Luna Nova 1 · ghép ${lunaNovaCapturedFrameCount}/8 khung · output 60MP"
                                    captureUseLunaNova ->
                                        "Luna Nova 1 rejected · " + (lunaNovaFailureReason ?: "native processor failed")
                                    captureUseNightShot && nightShotMerged -> "Night Shot · ghép đa khung"
                                    captureUseNightShot -> "Night Shot · chụp đêm"
                                    captureUseDeviceProcessing && deviceProcessingApplied -> "Xử lý ảnh gốc thiết bị · ISP + tối ưu tông/chi tiết"
                                    captureUseDeviceProcessing -> "Xử lý ảnh gốc thiết bị chưa hoàn tất · giữ ảnh JPEG"
                                    else -> "Chụp ảnh thường"
                                }
                                val inspectorOutputSize =
                                    "${finalJpegDimensionsFromHeader.first}×${finalJpegDimensionsFromHeader.second} · " +
                                        "${(finalJpegPixelsFromHeader + 500_000L) / 1_000_000L}MP canvas" +
                                        (if (finalPhotoContentPixelsFromExif != null) {
                                            " · ${(finalPhotoPixels + 500_000L) / 1_000_000L}MP photo"
                                        } else " · JPEG header")
                                appPrefs.edit()
                                    .putString("photo_lunanova_status:$saved", inspectorNovaStatus)
                                    .putString("photo_camera_id:$saved", activeCameraDetails?.id ?: "Không công bố")
                                    .putString("photo_physical_camera_id:$saved", activePhysicalCameraId ?: "HAL không công bố")
                                    .putString("photo_output_size:$saved", inspectorOutputSize)
                                    .putString(
                                        "photo_digital_zoom:$saved",
                                        when {
                                            digitalZoomApplied && digitalXmpPublished ->
                                                "DIGITAL total=$captureRequestedZoomRatio camera=${captureZoomPlan.cameraControlZoomRatio} crop=$captureDigitalCropRatio"
                                            digitalZoomApplied ->
                                                "DIGITAL pixels applied; XMP write failed"
                                            captureDigitalCropRatio > 1.001f ->
                                                "Digital crop failed; original camera JPEG retained"
                                            else -> "Camera-controlled zoom=$captureRequestedZoomRatio"
                                        }
                                    )
                                    .apply()
                                withContext(Dispatchers.Main) {
                                    processingProgress = 98
                                    processingEtaSeconds = 1
                                }
                                withContext(Dispatchers.Main) {
                                    lastUri = saved
                                    thumbnailRequestKey++
                                    processingProgress = 100
                                    val watermarkRequested = WatermarkPreferences.isEnabled(appPrefs)
                                    if (captureIsUltraHdr && watermarkRequested) {
                                        android.util.Log.i(
                                            "FUJI_WATERMARK",
                                            "Skipped watermark on Ultra HDR to preserve the original gain map."
                                        )
                                    }
                                    val actualOutputMp =
                                        ((finalJpegPixelsFromHeader + 500_000L) / 1_000_000L).toInt()
                                    val message = when {
                                        captureUseLunaNova && multiFrameMerged && outputResolutionApplied && orientationLabelFixed ->
                                            "Đã lưu Luna Nova 1 · 60MP."
                                        captureUseLunaNova && !multiFrameMerged ->
                                            "Luna Nova 1 không hoàn tất: " +
                                                (lunaNovaFailureReason ?: "không có kết quả fusion hợp lệ") +
                                                ". Ảnh Nova bị từ chối, không thay bằng bộ xử lý cũ."
                                        captureUseLunaNova && multiFrameMerged && !outputResolutionApplied ->
                                            "Luna Nova 1 không thể xuất JPEG 60MP an toàn; ảnh bị từ chối."
                                        captureUseNightShot && nightShotMerged && orientationLabelFixed ->
                                            "Đã lưu Night Shot."
                                        captureUseNightShot && !nightShotMerged ->
                                            "Night Shot không hoàn tất; ảnh ghép bị từ chối."
                                        captureIsUltraHdr && watermarkRequested && orientationLabelFixed ->
                                            localizedUiText(context, "Đã lưu Ultra HDR nguyên bản và giữ gain map. Watermark được bỏ qua để bảo toàn gain map.")
                                        captureIsUltraHdr && orientationLabelFixed -> "Đã lưu Ultra HDR nguyên bản và giữ gain map."
                                        captureIsUltraHdr && watermarkRequested ->
                                            localizedUiText(context, "Đã lưu Ultra HDR nguyên bản. Watermark được bỏ qua để bảo toàn gain map.")
                                        captureIsUltraHdr -> "Đã lưu tệp Ultra HDR nguyên bản; giữ nguyên gain map."
                                        stamped && lookApplied && orientationLabelFixed -> "Đã lưu ảnh đúng tỉ lệ, đúng hướng, có màu và watermark."
                                        stamped && orientationLabelFixed -> "Đã lưu ảnh đúng tỉ lệ, đúng hướng và có watermark."
                                        stamped -> "Watermark đã đóng nhưng tỉ lệ/hướng ảnh chưa được xác minh."
                                        watermarkRequested && !stamped -> "Ảnh đã lưu nhưng watermark chưa được đóng. Kiểm tra lại mục Watermark."
                                        lookApplied && orientationLabelFixed -> "Đã lưu ảnh đúng tỉ lệ, đúng hướng và áp dụng bộ lọc màu."
                                        lookApplied -> "Đã áp dụng màu nhưng chưa xác minh được tỉ lệ/hướng ảnh."
                                        orientationLabelFixed && outputResolutionApplied -> "Đã lưu ảnh đã tối ưu kích thước đầu ra."
                                        orientationLabelFixed -> "Đã lưu ảnh đúng tỉ lệ và chuẩn hóa metadata vào album."
                                        else -> "Ảnh đã lưu nhưng chưa xác minh được tỉ lệ/hướng metadata. Hãy kiểm tra lại ảnh."
                                    }
                                    val digitalZoomSuffix = when {
                                        digitalZoomApplied && digitalXmpPublished ->
                                            " " + context.getString(R.string.digital_zoom_success)
                                        digitalZoomApplied ->
                                            " " + context.getString(R.string.digital_zoom_xmp_failed)
                                        captureDigitalCropRatio > 1.001f ->
                                            " " + context.getString(R.string.digital_zoom_crop_failed)
                                        else -> ""
                                    }
                                    val finalMessage = (if (captureIsUltraHdr) message
                                        else message) +
                                        digitalZoomSuffix
                                    val deviceProcessingSuffix = when {
                                        !captureUseDeviceProcessing -> ""
                                        deviceProcessingApplied -> " Xử lý ảnh gốc thiết bị đã hoàn tất: tối ưu dải sáng và độ sắc nét."
                                        else -> " Bước xử lý ảnh gốc thiết bị không hoàn tất; ảnh JPEG gốc vẫn được giữ."
                                    }
                                    val lunaNovaStatusSuffix = when {
                                        captureUseLunaNova && multiFrameMerged ->
                                            " Luna Nova 1 đã ghép $lunaNovaCapturedFrameCount/8 khung và xuất JPEG 60MP."
                                        captureUseLunaNova ->
                                            " Luna Nova 1 không hoàn tất; ảnh đầu ra đã bị từ chối."
                                        else -> ""
                                    }
                                    android.util.Log.i("FUJI_CAPTURE", finalMessage + deviceProcessingSuffix + lunaNovaStatusSuffix)
                                }
                                delay(450)
                                withContext(Dispatchers.Main) {
                                    isProcessing = false
                                    processingProgress = 0
                                    processingEtaSeconds = -1
                                    multiFrameHoldActive = false
                                    multiFrameRenderStarted = false
                                }
                            } catch (failure: Throwable) {
                                if (failure is kotlinx.coroutines.CancellationException) throw failure
                                if (captureUseLunaNova && captureRejectionReason == null) {
                                    captureRejectionReason = CaptureRejectionReason.SELECTED_MODEL
                                    CrashContextDiagnostics.recordUiEvent(
                                        "LUNANOVA_REJECTED reason=unclassified_pipeline_failure no_gallery_publish=true"
                                    )
                                }
                                runCatching { recordStageDimensions("Ảnh tại thời điểm lỗi") }
                                    .onFailure { android.util.Log.w("FUJI_LUNANOVA", "Could not snapshot failed-stage dimensions", it) }
                                val reason = failure.message?.takeIf { it.isNotBlank() }
                                    ?: failure.javaClass.simpleName
                                if (captureUseLunaNova) {
                                    LunaNovaDiagnostics.recordFailure(
                                        context,
                                        "LUNA_NOVA_CAPTURE_TRANSACTION_FAILED",
                                        "stage=camera_capture_transaction_catch; mode=$captureLunaNovaModeLabel; " +
                                            "capturedFrames=$lunaNovaCapturedFrameCount; minimumFrames=$minimumFramesRequired; " +
                                            "captureElapsedMs=$captureStageDurationMs; mergeElapsedMs=$mergeDurationMs; " +
                                            "rejection=$captureRejectionReason; failureReason=${lunaNovaFailureReason ?: "none"}; " +
                                            "outputPreflightVerified=$novaTilePreflightReady; stageDimensions=${stageDimensions.entries.joinToString { "${it.key}=${it.value.first}x${it.value.second}" }}; " +
                                            "runtimeLastError=${LunaNovaAiRuntime.lastError() ?: "none"}",
                                        failure
                                    )
                                }
                                android.util.Log.e(
                                    "FUJI_LUNANOVA",
                                    if (captureUseLunaNova) {
                                        "Selected LunaNova output rejected; no fallback JPEG will be published. reason=$reason"
                                    } else {
                                        "Capture processing pipeline failed; preserving the valid capture where permitted. reason=$reason"
                                    },
                                    failure
                                )
                                val failedDimensions = if (
                                    captureRejectionReason != null &&
                                    rejectedOutputDimensions.first > 0 &&
                                    rejectedOutputDimensions.second > 0
                                ) {
                                    rejectedOutputDimensions
                                } else withContext(Dispatchers.IO) {
                                    CaptureDiagnostics.readImageDimensions(context, saved)
                                }
                                val failedRuntime = Runtime.getRuntime()
                                val failedHeapBytes = (failedRuntime.totalMemory() - failedRuntime.freeMemory()).coerceAtLeast(0L)
                                val failedMode = when {
                                    captureUseLunaNova -> "Luna Nova 1"
                                    captureUseLunaNova -> "Luna Nova 1"
                                    captureUseNightShot -> "Night Shot"
                                    mode == "Pro" -> "Pro"
                                    else -> "Thường"
                                }
                                CaptureDiagnostics.record(
                                    context,
                                    CaptureDiagnosticEntry(
                                        timestamp = captureTimestampMillis,
                                        mode = failedMode,
                                        filter = appPrefs.getString("selected_filter", "Không") ?: "Không",
                                        watermarkEnabled = watermarkExpectedForCapture,
                                        watermarkPrinted = watermarkExpectedForCapture && watermarkVerifiedForCapture,
                                        outputWidth = failedDimensions.first,
                                        outputHeight = failedDimensions.second,
                                        stageTimesMs = mapOf(
                                            "Chụp" to captureStageDurationMs,
                                            "Ghép" to mergeDurationMs,
                                            "Nâng" to (exportStageDurations["Nâng"] ?: outputResolutionDurationMs),
                                            "Bộ lọc" to (exportStageDurations["Bộ lọc"] ?: -1L),
                                            "Watermark" to (exportStageDurations["Watermark"] ?: watermarkDurationMs),
                                            "Mã hóa" to (exportStageDurations["Mã hóa"] ?: -1L),
                                            "Ghi file" to (exportStageDurations["Ghi file"] ?: -1L)
                                        ),
                                        stageDimensions = stageDimensions.toMap(),
                                        peakMemoryBytes = failedHeapBytes,
                                        hudRecompositions = (UiRecompositionCounters.hudCompositionCount() - hudRecompositionsAtCapture).coerceAtLeast(0L),
zoomRecompositions = (UiRecompositionCounters.zoomCompositionCount() - zoomRecompositionsAtCapture).coerceAtLeast(0L),
droppedFrameReports = (CameraFrameMetricsDiagnostics.totalDroppedCallbackReportCount() - droppedFrameReportsAtCapture).coerceAtLeast(0L),
                                        errorMessage = reason
                                    )
                                )
                                CaptureDiagnostics.recordWarning(context, "$failedMode failed: $reason")
                                if (captureRejectionReason != null || captureFilterExportFailed) {
                                    val deletedRows = runCatching {
                                        withContext(Dispatchers.IO) {
                                            context.contentResolver.delete(saved, null, null)
                                        }
                                    }.onFailure {
                                        android.util.Log.e("FUJI_LUNANOVA", "Could not delete rejected output", it)
                                    }.getOrDefault(0)
                                    android.util.Log.e(
                                        "FUJI_LUNANOVA",
                                        "REJECTED_OUTPUT_CLEANUP uri=$saved deletedRows=$deletedRows " +
                                            "reason=$captureRejectionReason; rejected IS_PENDING output is not published"
                                    )
                                    if (deletedRows == 0) {
                                        CaptureDiagnostics.recordWarning(
                                            context,
                                            "Ảnh chưa qua xác minh filter/model và vẫn giữ IS_PENDING vì MediaStore không xác nhận xóa; uri=$saved"
                                        )
                                    }
                                } else {
                                    runCatching {
                                        context.contentResolver.update(
                                            saved,
                                            ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) },
                                            null,
                                            null
                                        )
                                    }.onFailure {
                                        android.util.Log.e("FUJI_LUNANOVA", "Could not publish the preserved capture", it)
                                    }
                                }
                                withContext(Dispatchers.Main) {
                                    lastUri = if (captureRejectionReason != null) null else saved
                                    thumbnailRequestKey++
                                    isProcessing = false
                                    processingProgress = 0
                                    processingEtaSeconds = -1
                                    nightShotCaptureInProgress = false
                                    multiFrameHoldActive = false
                                    multiFrameRenderStarted = false
                                    val failureText = captureRejectionReason?.let(::captureRejectionHeadline)
                                        ?: "Ảnh đã chụp nhưng hậu kỳ gặp lỗi; tệp ảnh hợp lệ gần nhất đã được giữ. Lý do:"
                                    localizedToast(
                                        context,
                                        localizedUiText(context, failureText) + " " + reason,
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            } finally {
                                withContext(Dispatchers.Main.immediate) {
                                    capturePipelineInFlight = false
                                }
                            }
                            }
                        } else {
                            releaseStackCaptureLocks()
                            nightShotCaptureInProgress = false
                            multiFrameHoldActive = false
                            multiFrameRenderStarted = false
                            isProcessing = false
                            processingProgress = 0
                            capturePipelineInFlight = false
                            localizedToast(context, "Ảnh đã chụp nhưng MediaStore không trả về URI.", Toast.LENGTH_LONG).show()
                        }
                    }
                    override fun onError(exception: androidx.camera.core.ImageCaptureException) {
                        captureOutputCallbackLease.onCaptureFailed()
                        captureSubmissionInFlight = false
                        capturePipelineInFlight = false
                        releaseStackCaptureLocks()
                        activeLivePhotoRecording?.stop()
                        nightShotCaptureInProgress = false
                        multiFrameHoldActive = false
                        multiFrameRenderStarted = false
                        isProcessing = false
                        processingProgress = 0
                        // releaseStackCaptureLocks() restores only temporary stack locks.
                        // Preserve persistent Camera2 controls and the current zoom on errors.
                        val captureErrorText = exception.message ?: exception.javaClass.simpleName
                        val cameraGraphClosed = captureErrorText.contains("closed", ignoreCase = true) &&
                            (captureErrorText.contains("graph", ignoreCase = true) ||
                                captureErrorText.contains("session", ignoreCase = true))
                        CrashContextDiagnostics.recordUiEvent(
                            "CAPTURE_REQUEST_FAILED nova=$captureUseLunaNova generation=$captureBindGeneration " +
                                "cameraGraphClosed=$cameraGraphClosed reason=$captureErrorText"
                        )
                        if (captureUseLunaNova) {
                            LunaNovaDiagnostics.record(
                                context,
                                "IMAGE_CAPTURE_REQUEST_FAILED",
                                "mode=$captureLunaNovaModeLabel; generation=$captureBindGeneration; " +
                                    "cameraGraphClosed=$cameraGraphClosed; reason=$captureErrorText",
                                exception
                            )
                        }
                        android.util.Log.e(
                            "FUJI_CAPTURE",
                            "ImageCapture request failed nova=$captureUseLunaNova " +
                                "generation=$captureBindGeneration graphClosed=$cameraGraphClosed",
                            exception
                        )
                        if (cameraGraphClosed && cameraScreenVisible) {
                            // CameraX can leave PreviewView bound to a closed graph after this
                            // error. Request one guarded rebind after the capture lease is released.
                            if ((captureUseLunaNova || captureUseNightShot) && !cameraGraphRecoveryRetryUsed) {
                                cameraGraphRecoveryRetryUsed = true
                                cameraGraphRecoveryRetryPending = true
                                cameraGraphRecoveryRetrySignature =
                                    "$mode|$lunaNovaMode|$nightShotMode|$rawCaptureMode"
                                cameraGraphRecoveryStartGeneration = captureBindGeneration
                            }
                            captureSetupReady = false
                            previewLiveFrameValidated = false
                            deepCameraRebindToken++
                            CrashContextDiagnostics.recordUiEvent(
                                "CAMERA_GRAPH_CLOSED_REBIND_REQUESTED generation=$captureBindGeneration"
                            )
                        }
                        localizedToast(context, "Lỗi chụp ảnh: $captureErrorText", Toast.LENGTH_LONG).show()
                    }
                }
            if (captureUseLivePhoto) {
                val liveVideoCapture = videoCaptureUseCase
                if (liveVideoCapture == null) {
                    localizedToast(
                        context,
                        "Live Photo chưa sẵn sàng: camera chưa tạo được luồng video. Ảnh chưa được chụp.",
                        Toast.LENGTH_LONG
                    ).show()
                    return@launch
                }
                livePhotoCaptureInProgress = true
                liveVideoCapture.targetRotation = initialDeviceRotation
                val liveVideoName = "${name}_LIVE"
                val videoValues = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, "$liveVideoName.mp4")
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/FujifilmMode/LivePhoto")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
                val videoOptions = MediaStoreOutputOptions.Builder(
                    context.contentResolver,
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                ).setContentValues(videoValues).build()
                val recordingStarted = CompletableDeferred<Boolean>()
                try {
                    activeLivePhotoRecording = liveVideoCapture.output
                        .prepareRecording(context, videoOptions)
                        .start(mainExecutor) { event ->
                            when (event) {
                                is VideoRecordEvent.Start -> {
                                    if (!recordingStarted.isCompleted) recordingStarted.complete(true)
                                    android.util.Log.i("FUJI_LIVE_PHOTO", "Motion clip started: $liveVideoName")
                                }
                                is VideoRecordEvent.Finalize -> {
                                    if (!recordingStarted.isCompleted) recordingStarted.complete(false)
                                    val videoUri = event.outputResults.outputUri
                                    val published = if (!event.hasError() && videoUri != Uri.EMPTY) {
                                        runCatching {
                                            context.contentResolver.update(
                                                videoUri,
                                                ContentValues().apply {
                                                    put(MediaStore.Video.Media.IS_PENDING, 0)
                                                },
                                                null,
                                                null
                                            ) > 0
                                        }.getOrDefault(false)
                                    } else false
                                    if (!published && videoUri != Uri.EMPTY) {
                                        runCatching { context.contentResolver.delete(videoUri, null, null) }
                                    }
                                    android.util.Log.i(
                                        "FUJI_LIVE_PHOTO",
                                        "Motion clip finalized uri=$videoUri success=$published error=${event.error}"
                                    )
                                    mainExecutor.execute {
                                        livePhotoCaptureInProgress = false
                                        localizedToast(
                                            context,
                                            if (published) {
                                                "Đã lưu Live Photo: ảnh $name.jpg và clip $liveVideoName.mp4 trong Movies/FujifilmMode/LivePhoto."
                                            } else {
                                                "Không lưu được clip Live Photo; ảnh tĩnh vẫn được giữ nếu đã chụp thành công."
                                            },
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            }
                        }
                    val didStart = withTimeoutOrNull(2_500L) { recordingStarted.await() } == true
                    if (!didStart) {
                        activeLivePhotoRecording?.stop()
                        activeLivePhotoRecording = null
                        livePhotoCaptureInProgress = false
                        localizedToast(
                            context,
                            "Camera không bắt đầu được clip Live Photo. Ảnh chưa được chụp.",
                            Toast.LENGTH_LONG
                        ).show()
                        return@launch
                    }
                    delay(700L)
                } catch (livePhotoError: Exception) {
                    activeLivePhotoRecording?.stop()
                    activeLivePhotoRecording = null
                    livePhotoCaptureInProgress = false
                    android.util.Log.e("FUJI_LIVE_PHOTO", "Could not start motion clip", livePhotoError)
                    localizedToast(
                        context,
                        "Live Photo không khởi động được: ${livePhotoError.message ?: "lỗi camera"}. Ảnh chưa được chụp.",
                        Toast.LENGTH_LONG
                    ).show()
                    return@launch
                }
            }
            // The user can rotate or switch the active camera while a timer or Live Photo
            // setup is suspending this capture coroutine. Never submit an ImageCapture object
            // whose CameraGraph has already been unbound by a newer bind generation.
            if (!captureSetupReady || cameraBindGeneration != captureBindGeneration ||
                camera !== activeCamera || imageCapture !== capture
            ) {
                releaseStackCaptureLocks()
                activeLivePhotoRecording?.stop()
                activeLivePhotoRecording = null
                livePhotoCaptureInProgress = false
                nightShotCaptureInProgress = false
                multiFrameHoldActive = false
                multiFrameRenderStarted = false
                isProcessing = false
                processingProgress = 0
                processingEtaSeconds = -1
                localizedToast(
                    context,
                    "Camera vừa đổi phiên; chưa gửi lệnh chụp. Hãy bấm chụp lại khi preview ổn định.",
                    Toast.LENGTH_LONG
                ).show()
                android.util.Log.w(
                    "FUJI_CAPTURE",
                    "CAPTURE_NOT_SUBMITTED staleGraph=true captureGeneration=$captureBindGeneration currentGeneration=$cameraBindGeneration"
                )
                return@launch
            }
            // Capture an up-to-date, validated frame immediately before still submission.
            // If the HAL pauses preview for ImageCapture, the LCD can continue showing this
            // real frame instead of exposing the temporary black Surface gap.
            retainUsablePreviewSnapshot("shutter")
            captureRequestAtMs = SystemClock.elapsedRealtime()
            capture.flashMode = if (flashPulseEnabled && !front) {
                ImageCapture.FLASH_MODE_ON
            } else {
                ImageCapture.FLASH_MODE_OFF
            }
            // The HAL may pause the preview stream during a still request. Keep the
            // verified frame visible until PreviewView produces two readable frames again.
            previewLiveFrameValidated = false
            captureSubmissionInFlight = true
            capturePipelineInFlight = true
            try {
                if (capture.outputFormat == ImageCapture.OUTPUT_FORMAT_RAW_JPEG) {
                    capture.takePicture(
                        rawOutput,
                        output,
                        ContextCompat.getMainExecutor(context),
                        imageSavedCallback
                    )
                } else {
                    capture.takePicture(
                        if (capture.outputFormat == ImageCapture.OUTPUT_FORMAT_RAW) rawOutput else output,
                        ContextCompat.getMainExecutor(context),
                        imageSavedCallback
                    )
                }
            } catch (submitError: Exception) {
                captureSubmissionInFlight = false
                capturePipelineInFlight = false
                throw submitError
            }
            if (captureUseLivePhoto && activeLivePhotoRecording != null) {
                delay(1_000L)
                runCatching { activeLivePhotoRecording?.stop() }
                    .onFailure {
                        android.util.Log.w("FUJI_LIVE_PHOTO", "Could not stop motion clip cleanly", it)
                    }
            }
        }
    }

    val zoomHoldTimingNanos = remember { LongArray(2) }
    fun queueZoomHoldFrame(direction: Int, minimumZoom: Float, maximumZoom: Float) {
        if (xHalfModeEnabled) {
            val lockedZoom = XHalfModePolicy.lockedZoomRatio()
            zoomSel = lockedZoom
            zoomBarDrawRatio.floatValue = lockedZoom
            actualZoomRatio = lockedZoom
            digitalZoomCropScale = lockedZoom
            return
        }
        val now = SystemClock.elapsedRealtimeNanos()
        val previous = zoomHoldTimingNanos[0]
        // Camera commands are coalesced at 30 Hz below; avoid doing duplicate
        // zoom planning and haptic work at twice that input cadence.
        if (!shouldEmitCameraZoomHoldFrame(previous, now)) return
        val elapsedSeconds = cameraZoomHoldElapsedSeconds(previous, now)
        if (zoomHoldTimingNanos[1] == 0L) zoomHoldTimingNanos[1] = now
        zoomHoldTimingNanos[0] = now
        zoomHoldDirection[0] = direction
        val heldSeconds = ((now - zoomHoldTimingNanos[1]).coerceAtLeast(0L) / 1_000_000_000f)
        val speed = XPro3ModePolicy.zoomSpeed((heldSeconds * 1_000f).toLong())
        val current = zoomBarDrawRatio.floatValue
        val next = (current * exp(direction * speed * elapsedSeconds)).coerceIn(minimumZoom, maximumZoom)
        if (abs(next - current) >= 0.0005f) {
            beginZoomBarInteraction()
            if (appPrefs.getBoolean("haptic_feedback_enabled", true)) {
                zoomHapticMilestonesCrossed(current, next).forEach { milestone ->
                    localView.performHapticFeedback(
                        if (milestone == 1f) HapticFeedbackConstants.CONTEXT_CLICK
                        else HapticFeedbackConstants.CLOCK_TICK
                    )
                }
            }
            zoomBarDrawRatio.floatValue = next
            zoomInteractionGeneration[0]++
            zoomBarRequests.trySend(next to false)
        }
    }

    fun finishZoomHold() {
        zoomHoldDirection[0] = 0
        zoomHoldTimingNanos[0] = 0L
        zoomHoldTimingNanos[1] = 0L
        zoomInteractionGeneration[0]++
        zoomBarRequests.trySend(zoomBarDrawRatio.floatValue to true)
        finishZoomBarInteractionSoon()
    }

    /**
     * Re-route only when a standalone rear camera is present in both CameraKit's
     * enumerated inventory and CameraX's openable CameraInfo list. Nested physical IDs stay on
     * their logical parent and are switched by Camera2 CONTROL_ZOOM_RATIO.
     *
     * Returns the route and whether the currently bound CameraX camera matches it.
     */
    fun syncIndependentZoomCameraRoute(
        requestedTotalZoom: Float,
        active: androidx.camera.core.Camera
    ): Pair<ZoomCameraLensRoute?, Boolean> {
        if (xHalfModeEnabled) {
            runCatching { active.cameraControl.setZoomRatio(XHalfModePolicy.lockedZoomRatio()) }
            return null to true
        }
        if (front) return null to true
        val assessment = Camera2Info.opticalZoomAssessment(
            activeCameraDetails,
            activePhysicalCameraDetails,
            camera2Inventory
        )
        val mainEquivalent = assessment.mainEquivalent35Mm
            ?: zoomCameraLensOptions.firstOrNull { it.cameraId == zoomDefaultCameraId }?.equivalent35Mm
        val currentId = CameraKit.cameraIdOf(active.cameraInfo)
        val route = resolveIndependentZoomCameraRoute(
            requestedTotalZoomRatio = requestedTotalZoom,
            defaultCameraId = zoomDefaultCameraId,
            mainEquivalent35Mm = mainEquivalent,
            availableLenses = zoomCameraLensOptions,
            activeCameraId = currentId
        )
        val preferredId = route?.cameraId?.takeIf { it != zoomDefaultCameraId }
        if (preferredId != zoomPreferredCameraId) {
            // A standalone lens change requires a CameraGraph rebind. Retain the LCD
            // frame until the replacement optical camera is actually rendering.
            previewLiveFrameValidated = false
            // Disable shutter
            // immediately so a tap cannot capture from the old lens after the UI has
            // already moved to the new zoom route.
            captureSetupReady = false
            zoomPreferredCameraId = preferredId
            appPrefs.edit().putFloat("camera_zoom_ratio", requestedTotalZoom).apply()
            android.util.Log.i(
                "FUJI_ZOOM_LENS_ROUTE",
                "REQUEST total=$requestedTotalZoom cameraId=${preferredId ?: zoomDefaultCameraId ?: "default"}"
            )
        }
        val expectedId = preferredId ?: zoomDefaultCameraId
        val ready = expectedId == null || currentId == expectedId
        return route to ready
    }

    fun animateZoomTo(targetRatio: Float) {
        val activeCamera = camera ?: return
        val state = activeCamera.cameraInfo.zoomState.value ?: return
        val zoomAssessment = Camera2Info.opticalZoomAssessment(activeCameraDetails, activePhysicalCameraDetails, camera2Inventory)
        val cameraReportedMaximum = Camera2Info.cameraReportedZoomMax(activeCameraDetails, state.maxZoomRatio)
        val selectableMax = maxTotalSelectableZoom(cameraReportedMaximum, zoomAssessment)
        val safeTarget = targetRatio.coerceIn(state.minZoomRatio, selectableMax)
        val start = zoomSel
        val crossesLensBoundary = (start < 0.98f && safeTarget >= 0.98f) ||
            (start >= 0.98f && safeTarget < 0.98f)
        val thisZoomAnimationGeneration = ++zoomAnimationGeneration[0]
        zoomAnimationActive = true
        zoomAnimationJob?.cancel()
        if (appPrefs.getBoolean("haptic_feedback_enabled", true)) {
            zoomHapticMilestonesCrossed(start, safeTarget).forEach { milestone ->
                localView.performHapticFeedback(
                    if (milestone == 1f) HapticFeedbackConstants.CONTEXT_CLICK
                    else HapticFeedbackConstants.CLOCK_TICK
                )
            }
        }
        if (crossesLensBoundary) {
            lensTransitionLabel = if (safeTarget < 0.98f) "SIÊU RỘNG" else "CAM THƯỜNG"
            lensTransitionVisible = true
            scope.launch {
                delay(if (dispReducedMotion) 40L else 180L)
                lensTransitionVisible = false
            }
        }
        zoomAnimationJob = scope.launch {
            try {
                var lastZoomCameraCommandNs = 0L
                var lastRouteSyncNs = 0L
                var cachedZoomRoute: ZoomCameraLensRoute? = null
                var cachedZoomRouteReady = true
                val animatedZoom = Animatable(start)
                animatedZoom.animateTo(
                    targetValue = safeTarget,
                    animationSpec = spring(dampingRatio = 0.90f, stiffness = 360f)
                ) {
                    val plan = resolveZoomExecutionPlan(
                        requestedZoomRatio = value,
                        minimumCameraRatio = state.minZoomRatio,
                        cameraReportedMaximum = cameraReportedMaximum,
                        assessment = zoomAssessment
                    )
                    val nowNs = SystemClock.elapsedRealtimeNanos()
                    // Lens routing is a discrete operation. Resolve it at most every 120ms,
                    // not on every animation frame; repeated route checks during a physical
                    // lens transition previously created visible zoom pauses on some devices.
                    if (lastRouteSyncNs == 0L ||
                        nowNs - lastRouteSyncNs >= 120_000_000L ||
                        value >= safeTarget - 0.0001f
                    ) {
                        val resolvedRoute = syncIndependentZoomCameraRoute(plan.effectiveZoomRatio, activeCamera)
                        cachedZoomRoute = resolvedRoute.first
                        cachedZoomRouteReady = resolvedRoute.second
                        lastRouteSyncNs = nowNs
                    }
                    val independentRoute = cachedZoomRoute
                    val routeReady = cachedZoomRouteReady
                    val requestedCameraRatio = independentRoute?.cameraControlZoomRatio
                        ?: plan.cameraControlZoomRatio
                    val requestedCropRatio = independentRoute?.digitalCropRatio
                        ?: plan.digitalCropRatio
                    val currentCameraRatio = activeCamera.cameraInfo.zoomState.value?.zoomRatio ?: state.zoomRatio
                if (routeReady && abs(currentCameraRatio - requestedCameraRatio) > 0.002f &&
                    (lastZoomCameraCommandNs == 0L || nowNs - lastZoomCameraCommandNs >= 33_333_333L ||
                        value >= safeTarget - 0.0001f)
                ) {
                    applyCameraZoomRatio(
                        camera = activeCamera,
                        requestedRatio = requestedCameraRatio,
                        cameraXMinimum = state.minZoomRatio,
                        cameraXMaximum = state.maxZoomRatio,
                        camera2Minimum = activeCameraDetails?.controlZoomRatioMin,
                        camera2Maximum = activeCameraDetails?.controlZoomRatioMax
                    )
                    lastZoomCameraCommandNs = nowNs
                }
                zoomSel = plan.effectiveZoomRatio
                zoomBarDrawRatio.floatValue = plan.effectiveZoomRatio
                actualZoomRatio = plan.effectiveZoomRatio
                digitalZoomCropScale = requestedCropRatio
                zoomInteractionGeneration[0]++
                }
                appPrefs.edit().putFloat("camera_zoom_ratio", safeTarget).apply()
            } finally {
                if (thisZoomAnimationGeneration == zoomAnimationGeneration[0]) {
                    zoomAnimationActive = false
                }
            }
        }
    }

    val zoomBarCameraState = rememberUpdatedState(camera)
    val zoomBarDetailsState = rememberUpdatedState(activeCameraDetails)
    val zoomBarPhysicalDetailsState = rememberUpdatedState(activePhysicalCameraDetails)
    val zoomBarInventoryState = rememberUpdatedState(camera2Inventory)
    LaunchedEffect(zoomBarRequests, xHalfModeEnabled) {
        var lastZoomCameraCommandNs = 0L
        for (firstRequest in zoomBarRequests) {
            // Coalesce pointer movement and limit hardware zoom requests to 30Hz.
            val nowNs = SystemClock.elapsedRealtimeNanos()
            val waitNs = if (lastZoomCameraCommandNs == 0L) 0L
                else (33_333_333L - (nowNs - lastZoomCameraCommandNs)).coerceAtLeast(0L)
            if (waitNs > 0L) delay((waitNs / 1_000_000L).coerceAtLeast(1L))
            withFrameNanos { }
            var latestRequest = firstRequest
            while (true) {
                val pending = zoomBarRequests.tryReceive().getOrNull() ?: break
                latestRequest = pending
            }
            if (xHalfModeEnabled) {
                val lockedZoom = XHalfModePolicy.lockedZoomRatio()
                runCatching { zoomBarCameraState.value?.cameraControl?.setZoomRatio(lockedZoom) }
                zoomSel = lockedZoom
                actualZoomRatio = lockedZoom
                digitalZoomCropScale = lockedZoom
                zoomBarDrawRatio.floatValue = lockedZoom
                appPrefs.edit().putFloat("camera_zoom_ratio", lockedZoom).apply()
                lastZoomCameraCommandNs = SystemClock.elapsedRealtimeNanos()
                continue
            }
            val activeCamera = zoomBarCameraState.value ?: continue
            val cameraZoomState = activeCamera.cameraInfo.zoomState.value ?: continue
            val details = zoomBarDetailsState.value
            val physicalDetails = zoomBarPhysicalDetailsState.value
            val inventory = zoomBarInventoryState.value
            val assessment = Camera2Info.opticalZoomAssessment(details, physicalDetails, inventory)
            val reportedMaximum = Camera2Info.cameraReportedZoomMax(details, cameraZoomState.maxZoomRatio)
            val plan = resolveZoomExecutionPlan(
                requestedZoomRatio = latestRequest.first,
                minimumCameraRatio = cameraZoomState.minZoomRatio,
                cameraReportedMaximum = reportedMaximum,
                assessment = assessment
            )
            val (independentRoute, routeReady) =
                syncIndependentZoomCameraRoute(plan.effectiveZoomRatio, activeCamera)
            val requestedCameraRatio = independentRoute?.cameraControlZoomRatio
                ?: plan.cameraControlZoomRatio
            val requestedCropRatio = independentRoute?.digitalCropRatio
                ?: plan.digitalCropRatio
            val observedCameraRatio = activeCamera.cameraInfo.zoomState.value?.zoomRatio ?: cameraZoomState.zoomRatio
            if (routeReady && abs(observedCameraRatio - requestedCameraRatio) > 0.002f) {
                runCatching {
                    applyCameraZoomRatio(
                        camera = activeCamera,
                        requestedRatio = requestedCameraRatio,
                        cameraXMinimum = cameraZoomState.minZoomRatio,
                        cameraXMaximum = cameraZoomState.maxZoomRatio,
                        camera2Minimum = details?.controlZoomRatioMin,
                        camera2Maximum = details?.controlZoomRatioMax
                    )
                    lastZoomCameraCommandNs = SystemClock.elapsedRealtimeNanos()
                }.onFailure {
                    android.util.Log.w("FUJI_ZOOM_BAR", "Could not apply throttled zoom target=" + requestedCameraRatio, it)
                }
            }
            // Physical tele routing and residual crop move together during the drag.
            if (abs(digitalZoomCropScale - requestedCropRatio) > 0.001f) {
                digitalZoomCropScale = requestedCropRatio
            }
            if (abs(actualZoomRatio - plan.effectiveZoomRatio) > 0.001f) {
                actualZoomRatio = plan.effectiveZoomRatio
            }
            zoomBarDrawRatio.floatValue = plan.effectiveZoomRatio
            if (latestRequest.second) {
                zoomSel = plan.effectiveZoomRatio
                zoomInteractionGeneration[0]++
                appPrefs.edit().putFloat("camera_zoom_ratio", plan.effectiveZoomRatio).apply()
                android.util.Log.i(
                    "FUJI_ZOOM_BAR",
                    "DRAG_COMMIT effective=${plan.effectiveZoomRatio} camera=${plan.cameraControlZoomRatio}"
                )
            }
        }
    }

    val cameraInfo2 = camera?.cameraInfo?.let { runCatching { Camera2CameraInfo.from(it) }.getOrNull() }
    val requestCapabilities = cameraInfo2?.getCameraCharacteristic(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)
    val manualSensorSupported = requestCapabilities?.contains(
        CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR
    ) == true
    LaunchedEffect(captureSetupReady, manualSensorSupported, front, milkyWayStackEnabled) {
        if (captureSetupReady && milkyWayStackEnabled && (front || !manualSensorSupported)) {
            milkyWayStackEnabled = false
            localizedToast(
                context,
                "Đã tắt Milky Way Stack: camera đang chọn không có Manual Sensor phù hợp.",
                Toast.LENGTH_LONG
            ).show()
        }
    }
    val isoRange = if (manualSensorSupported) cameraInfo2?.getCameraCharacteristic(
        CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE
    ) else null
    val advertisedShutterRange = if (manualSensorSupported) cameraInfo2?.getCameraCharacteristic(
        CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE
    ) else null
    val shutterRange = advertisedShutterRange?.let { advertised ->
        effectiveCameraShutterRange(advertised.lower, advertised.upper)?.let { bounds ->
            Range(bounds.first, bounds.second)
        }
    }

    // These ranges are static per active camera. CaptureResult callbacks read them from
    // atomic holders so the callback never observes Compose state on a camera thread.
    androidx.compose.runtime.SideEffect {
        cameraUiIsoRange.set(isoRange)
        cameraUiShutterRange.set(shutterRange)
    }
    LaunchedEffect(manualIsoEnabled, manualIso, manualShutterEnabled, manualShutterNs, isoRange, shutterRange) {
        if (manualIsoEnabled) {
            cameraUiIsoText.value = "ISO $manualIso"
            val range = isoRange
            if (range != null) {
                val low = range.lower.coerceAtLeast(1)
                val high = range.upper.coerceAtLeast(low)
                cameraUiIsoFraction.floatValue =
                    if (high > low) {
                        (ln(manualIso.coerceIn(low, high).toDouble() / low) /
                            ln(high.toDouble() / low)).toFloat().coerceIn(0f, 1f)
                    } else 0.5f
            }
        }
        if (manualShutterEnabled) {
            val seconds = manualShutterNs / 1_000_000_000.0
            cameraUiShutterText.value = if (manualShutterNs > 0L) {
                if (seconds >= 0.5) "%.1f\"".format(Locale.US, seconds)
                else "1/${(1.0 / seconds).roundToInt()}"
            } else "AUTO"
            val range = shutterRange
            if (range != null) {
                val low = range.lower.coerceAtLeast(1L)
                val high = range.upper.coerceAtLeast(low)
                cameraUiShutterFraction.floatValue =
                    if (high > low) {
                        (ln(manualShutterNs.coerceIn(low, high).toDouble() / low) /
                            ln(high.toDouble() / low)).toFloat().coerceIn(0f, 1f)
                    } else 0.5f
            }
        }
    }
    val maxFocus = cameraInfo2?.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE) ?: 0f

    LaunchedEffect(manualFocus, maxFocus) {
        if (!manualFocusDragActive) {
            manualFocusDrawPositionState.floatValue =
                if (maxFocus > 0f) (manualFocus / maxFocus).coerceIn(0f, 1f) else 0f
        }
    }

    val pendingManualIsoValue = remember { intArrayOf(manualIso) }
    val pendingManualShutterValue = remember { longArrayOf(manualShutterNs) }
    val pendingManualIsoEnabled = remember { booleanArrayOf(manualIsoEnabled) }
    val pendingManualShutterEnabled = remember { booleanArrayOf(manualShutterEnabled) }
    var manualSensorDragActive by remember { mutableStateOf(false) }
    var lastManualSensorCommandAtMs by remember { mutableLongStateOf(0L) }
    var manualSensorCommandJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(manualIso, manualShutterNs, manualIsoEnabled, manualShutterEnabled) {
        if (!manualSensorDragActive) {
            pendingManualIsoValue[0] = manualIso
            pendingManualShutterValue[0] = manualShutterNs
            pendingManualIsoEnabled[0] = manualIsoEnabled
            pendingManualShutterEnabled[0] = manualShutterEnabled
        }
    }

    fun applyPendingManualSensorCommand(commit: Boolean) {
        val isoBounds = isoRange
        val shutterBounds = shutterRange
        val safeIso = isoBounds?.let { pendingManualIsoValue[0].coerceIn(it.lower, it.upper) }
            ?: pendingManualIsoValue[0].coerceAtLeast(1)
        val safeShutter = shutterBounds?.let {
            clampCameraShutterExposureNs(pendingManualShutterValue[0].coerceIn(it.lower, it.upper))
        } ?: clampCameraShutterExposureNs(pendingManualShutterValue[0])
        val useManualIso = pendingManualIsoEnabled[0]
        val useManualShutter = pendingManualShutterEnabled[0]
        camera?.let { active ->
            runCatching {
                applyCameraExposureState(
                    active, useManualIso, useManualShutter,
                    safeIso, safeShutter, latestCamera2Iso.get(), latestCamera2ShutterNs.get()
                )
            }.onFailure {
                android.util.Log.w("FUJI_EXPOSURE_SLIDER", "Could not apply queued ISO/SS command", it)
            }
        }
        lastManualSensorCommandAtMs = SystemClock.elapsedRealtime()
        if (commit) {
            manualIso = safeIso
            manualShutterNs = safeShutter
            manualIsoEnabled = useManualIso
            manualShutterEnabled = useManualShutter
            manualExposure = useManualIso || useManualShutter
            pendingManualIsoValue[0] = safeIso
            pendingManualShutterValue[0] = safeShutter
            manualSensorDragActive = false
            CrashContextDiagnostics.recordUiEvent(
                "EXPOSURE_SLIDER_COMMIT iso=$safeIso isoManual=$useManualIso shutterNs=$safeShutter shutterManual=$useManualShutter"
            )
        }
    }

    fun queueManualSensorCommand() {
        val elapsed = SystemClock.elapsedRealtime() - lastManualSensorCommandAtMs
        val waitMs = (Tuning.CAMERA_SLIDER_COMMAND_INTERVAL_MS - elapsed).coerceAtLeast(0L)
        if (waitMs == 0L) {
            manualSensorCommandJob?.cancel()
            manualSensorCommandJob = null
            applyPendingManualSensorCommand(commit = false)
        } else if (manualSensorCommandJob?.isActive != true) {
            manualSensorCommandJob = scope.launch {
                delay(waitMs)
                applyPendingManualSensorCommand(commit = false)
                manualSensorCommandJob = null
            }
        }
    }

    fun queueManualIsoFraction(fraction: Float) {
        if (!manualSensorAdjustmentsAllowed) return
        val range = isoRange ?: return
        val low = range.lower.coerceAtLeast(1)
        val high = range.upper.coerceAtMost(2400).coerceAtLeast(low)
        val logSpan = if (high > low) ln(high.toDouble() / low) else 0.0
        val thirdStops = (logSpan * fraction.coerceIn(0f, 1f) / ln(2.0) * 3.0).roundToInt()
        pendingManualIsoValue[0] = if (logSpan > 0.0) {
            (low * exp(ln(2.0) * thirdStops / 3.0)).roundToInt().coerceIn(low, high)
        } else low
        pendingManualIsoEnabled[0] = true
        pendingManualShutterValue[0] = manualShutterNs
        pendingManualShutterEnabled[0] = manualShutterEnabled
        manualSensorDragActive = true
        queueManualSensorCommand()
    }

    fun queueManualShutterFraction(fraction: Float) {
        if (!manualSensorAdjustmentsAllowed) return
        val range = shutterRange ?: return
        pendingManualShutterValue[0] = clampCameraShutterExposureNs(
            shutterFromFraction(fraction.coerceIn(0f, 1f), range.lower, range.upper)
                .coerceIn(range.lower, range.upper)
        )
        pendingManualIsoValue[0] = manualIso
        pendingManualIsoEnabled[0] = manualIsoEnabled
        pendingManualShutterEnabled[0] = true
        manualSensorDragActive = true
        queueManualSensorCommand()
    }

    fun commitManualSensorCommand() {
        manualSensorCommandJob?.cancel()
        manualSensorCommandJob = null
        applyPendingManualSensorCommand(commit = true)
    }

    fun applyManualFocusCommandNow(value: Float, persist: Boolean) {
        val safeMaximum = maxFocus.takeIf { it.isFinite() && it > 0f } ?: 0f
        val safeValue = if (safeMaximum > 0f) value.coerceIn(0f, safeMaximum) else 0f
        camera?.let { active ->
            runCatching { applyManualFocus(active, safeValue) }
                .onFailure { android.util.Log.w("FUJI_FOCUS", "Could not apply manual focus=$safeValue", it) }
        }
        lastManualFocusCommandAtMs = SystemClock.elapsedRealtime()
        if (persist) {
            // Commit to Compose/HUD state once; pointer movement has already been drawn locally.
            manualFocus = safeValue
            manualFocusDrawPositionState.floatValue =
                if (safeMaximum > 0f) (safeValue / safeMaximum).coerceIn(0f, 1f) else 0f
            pendingManualFocusValue[0] = safeValue
            appPrefs.edit().putFloat("pro_manual_focus", safeValue).putString("pro_af_mode", "MF").apply()
        }
    }

    fun queueManualFocusFraction(fraction: Float) {
        val safeFraction = fraction.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
        val safeValue = safeFraction * maxFocus.coerceAtLeast(0f)
        pendingManualFocusValue[0] = safeValue
        manualFocusDrawPositionState.floatValue = safeFraction
        if (!manualFocusDragActive) {
            manualFocusDragActive = true
            milkyWayInfinityFocusEnabled = false
            proAfMode = "MF"
            appPrefs.edit().putString("pro_af_mode", "MF").apply()
            invalidatePendingFocusLock(camera)
        }
        val elapsed = SystemClock.elapsedRealtime() - lastManualFocusCommandAtMs
        val waitMs = (Tuning.CAMERA_SLIDER_COMMAND_INTERVAL_MS - elapsed).coerceAtLeast(0L)
        if (waitMs == 0L) {
            manualFocusCommandJob?.cancel()
            manualFocusCommandJob = null
            applyManualFocusCommandNow(safeValue, persist = false)
        } else if (manualFocusCommandJob?.isActive != true) {
            manualFocusCommandJob = scope.launch {
                delay(waitMs)
                applyManualFocusCommandNow(pendingManualFocusValue[0], persist = false)
                manualFocusCommandJob = null
            }
        }
    }

    fun commitManualFocusCommand() {
        manualFocusCommandJob?.cancel()
        manualFocusCommandJob = null
        applyManualFocusCommandNow(pendingManualFocusValue[0], persist = true)
        manualFocusDragActive = false
        CrashContextDiagnostics.recordUiEvent(
            "FOCUS_DRAG_COMMIT value=" + String.format(Locale.US, "%.2f", pendingManualFocusValue[0])
        )
    }

    fun resetManualFocusToAuto() {
        manualFocusCommandJob?.cancel()
        manualFocusCommandJob = null
        manualFocusDragActive = false
        pendingManualFocusValue[0] = 0f
        manualFocus = 0f
        manualFocusDrawPositionState.floatValue = 0f
        milkyWayInfinityFocusEnabled = false
        appPrefs.edit().putFloat("pro_manual_focus", 0f).putString("pro_af_mode", "AF-S").apply()
        proAfMode = "AF-S"
        camera?.let { active -> runCatching { applyAutoFocus(active) } }
    }

    val availableAfModes = cameraInfo2?.getCameraCharacteristic(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES)
    fun selectProAfMode(nextMode: String) {
        val safeMode = nextMode.takeIf { it in setOf("AF-S", "AF-C", "MF") } ?: "AF-S"
        val mapped = camera2AfModeForProSelection(safeMode, availableAfModes)
        if (mapped == null) {
            android.util.Log.w(
                "FUJI_PRO_AF",
                "Unsupported AF mode=$safeMode cameraId=${camera?.let { CameraKit.cameraIdOf(it) } ?: "unknown"} available=${availableAfModes?.contentToString()}"
            )
            localizedToast(
                context,
                localizedUiText(context, "Chế độ lấy nét này không được camera hỗ trợ."),
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        proAfMode = safeMode
        appPrefs.edit().putString("pro_af_mode", safeMode).apply()
        if (safeMode != "MF") {
            manualFocus = 0f
            milkyWayInfinityFocusEnabled = false
            invalidatePendingFocusLock(camera)
        }
        camera?.let { active ->
            runCatching {
                val options = CaptureRequestOptions.Builder()
                    .setCaptureRequestOption(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
                    .setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, mapped)
                    .build()
                Camera2CameraControl.from(active.cameraControl).addCaptureRequestOptions(options)
            }.onFailure {
                android.util.Log.w("FUJI_PRO_AF", "Could not apply AF mode=$safeMode", it)
            }
        }
        android.util.Log.i("FUJI_PRO_AF", "AF mode=$safeMode camera2Mode=$mapped")
    }
    val manualInfinityFocusSupported = maxFocus >= 8f &&
        availableAfModes?.contains(CameraCharacteristics.CONTROL_AF_MODE_OFF) == true
    LaunchedEffect(camera, proAfMode, availableAfModes?.contentToString()) {
        val active = camera
        val mapped = camera2AfModeForProSelection(proAfMode, availableAfModes)
        if (active != null && mapped != null) {
            runCatching {
                val options = CaptureRequestOptions.Builder()
                    .setCaptureRequestOption(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
                    .setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, mapped)
                    .build()
                Camera2CameraControl.from(active.cameraControl).addCaptureRequestOptions(options)
            }.onFailure {
                android.util.Log.w("FUJI_PRO_AF", "Could not restore persisted AF mode=$proAfMode", it)
            }
        }
    }
    val batteryIndicatorColor = when {
        batteryCharging -> Color(0xFF5ED08A)
        batteryWarningState.lowRed -> Color(0xFFD8283C)
        batterySaverEnabled -> Color(0xFFF2C230)
        else -> Color.White
    }
    val evRange = camera?.cameraInfo?.exposureState?.exposureCompensationRange
    val evStep = camera?.cameraInfo?.exposureState?.exposureCompensationStep?.toFloat() ?: 0f
    val evText = if (evStep > 0f) "%+.1f".format(Locale.US, evIndex * evStep) else "0.0"
    val currentIso = if (manualIsoEnabled) manualIso else latestCamera2Iso.get()
    val isoText = currentIso.takeIf { it > 0 }?.toString() ?: "AUTO"
    val currentShutter = if (manualShutterEnabled) manualShutterNs else latestCamera2ShutterNs.get()
    val shutterText = if (currentShutter > 0) {
        val seconds = currentShutter / 1_000_000_000.0
        if (seconds >= 0.5) "%.1f\"".format(Locale.US, seconds)
        else "1/${(1.0 / seconds).roundToInt()}"
    } else "AUTO"
    val afText = when {
        focusLocked -> "AF-L"
        proAfMode == "MF" || manualFocus > 0f || milkyWayInfinityFocusEnabled -> "MF"
        else -> "AF"
    }
    val mainEquivalentFocal = activeCameraDetails?.eq35Mm?.takeIf { it.isFinite() && it > 0f }
        ?: activePhysicalCameraDetails.mapNotNull { it.eq35Mm }.filter { it.isFinite() && it > 0f }.minOrNull()
    val focalLengthText = mainEquivalentFocal?.let { "${(it * zoomSel).roundToInt()}mm" } ?: "--mm"
    val toneText = if (manualColorTempEnabled) "${manualColorTemp}K" else "AUTO"
    // Removed an unused 1Hz clock state; it triggered a full CameraScreen recomposition
    // every second but was not consumed by the generated camera HUD.

    // Milky Way setup advice is derived from the active camera's public Camera2 metadata
    // and the live preview's measured luminance. It is advisory; it cannot detect clouds,
    // moonlight or light pollution without external sky/location data.
    val skyEquivalentFocal = activeCameraDetails?.eq35Mm?.takeIf { it.isFinite() && it > 0f }
    val sensorExposureMaximumSeconds = activeCameraDetails?.exposureRange
        ?.substringAfter("..")
        ?.toFloatOrNull()
        ?.takeIf { it.isFinite() && it > 0f }
    val recommendedStarShutterSeconds = skyEquivalentFocal?.let { equivalent ->
        minOf(
            500f / equivalent,
            15f,
            sensorExposureMaximumSeconds ?: 15f,
            CAMERA_SHUTTER_MAX_EXPOSURE_NS / 1_000_000_000f
        ).coerceAtLeast(1f / 16_000f)
    }
    val advertisedIsoBounds = activeCameraDetails?.isoRange?.split("..")
    val advertisedIsoMinimum = advertisedIsoBounds?.getOrNull(0)?.toIntOrNull() ?: 50
    val advertisedIsoMaximum = advertisedIsoBounds?.getOrNull(1)?.toIntOrNull()
    val recommendedStarIso = advertisedIsoMaximum?.let { upper ->
        1600.coerceIn(advertisedIsoMinimum.coerceAtMost(upper), minOf(upper, 3200).coerceAtLeast(advertisedIsoMinimum.coerceAtMost(upper)))
    }
    val showMilkyWayAdvisor = false


    val orientationProgress by animateFloatAsState(
        targetValue = if (isLandscape) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 360f),
        label = "camera orientation transition"
    )

    val toolbarContent: @Composable (Modifier, Dp) -> Unit = { toolbarModifier, plateHeight ->
        Row(
            toolbarModifier.fillMaxWidth().height(plateHeight)
                .background(Brush.verticalGradient(listOf(Color(0xFF1B1D1F), Color(0xFF050607))))
                .drawWithContent {
                    drawContent()
                    val y = size.height - 0.5.dp.toPx()
                    drawLine(Color.White.copy(alpha = 0.24f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                }
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isLandscape) 9.dp else 4.dp)
        ) {
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(6.dp)).clickable { onOpenSettings() }, contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(25.dp)) {
                    val stroke = 2.dp.toPx()
                    for (i in 0..2) {
                        val y = size.height * (0.22f + i * 0.28f)
                        drawLine(Color.White, Offset(0f, y), Offset(size.width, y), stroke, cap = StrokeCap.Round)
                    }
                }
            }
            Box(Modifier.width(1.dp).height(30.dp).background(Color.White.copy(alpha = 0.55f)))
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(6.dp)).clickable { onFocusPeaking(!focusPeaking) }, contentAlignment = Alignment.Center) {
                FujiIconGlyph("focus-dot", Modifier.size(25.dp), if (focusPeaking) FujiCameraDesign.orange else Color.White)
            }
            Canvas(Modifier.width(38.dp).height(28.dp)) {
                val stroke = 4.dp.toPx()
                for (i in 0..2) {
                    val x = size.width * (i * 0.27f)
                    drawLine(Color.White.copy(alpha = 0.86f), Offset(x, size.height * 0.86f), Offset(x + size.width * 0.62f, size.height * 0.14f), stroke, cap = StrokeCap.Round)
                }
            }
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.size(38.dp).clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(Color(0xFFE5E7E8), Color(0xFF777D81), Color(0xFF303438))))
                    .border(1.dp, if (aeLocked) FujiCameraDesign.orange else Color(0xFFBFC4C7), CircleShape)
                    .clickable {
                        camera?.let { active ->
                            val next = !aeLocked
                            if (applyCameraAeLock(active, next)) {
                                aeLocked = next
                                CrashContextDiagnostics.recordUiEvent("AE_LOCK state=$next")
                            } else localizedToast(context, "Camera không hỗ trợ khóa phơi sáng AE-L.", Toast.LENGTH_SHORT).show()
                        }
                    },
                contentAlignment = Alignment.Center
            ) { Text("AE-L", color = Color(0xFF101214), fontSize = 8.sp, fontWeight = FontWeight.Bold) }
            Column(Modifier.width(if (isLandscape) 154.dp else 104.dp).height(44.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "Focus : " + if (manualFocus > 0f) String.format(Locale.US, "%.1f", manualFocus) else "0.0",
                    color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.fillMaxWidth().clickable {
                        resetManualFocusToAuto()
                    }
                )
                if (maxFocus > 0f && availableAfModes?.contains(CameraCharacteristics.CONTROL_AF_MODE_OFF) == true) {
                    FujiEvRuler(
                        position = (manualFocus / maxFocus).coerceIn(0f, 1f),
                        minimum = 0,
                        maximum = 1000,
                        heightDp = 22.dp,
                        positionState = manualFocusDrawPositionState,
                        onPositionCommit = { commitManualFocusCommand() },
                        onPositionChange = { value -> queueManualFocusFraction(value / 1000f) }
                    )
                } else {
                    Text("AF tự động", color = FujiCameraDesign.muted, fontSize = 8.sp)
                }
            }
            Box(
                Modifier.size(38.dp).clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(Color(0xFFE5E7E8), Color(0xFF777D81), Color(0xFF303438))))
                    .border(1.dp, if (focusLocked) FujiCameraDesign.orange else Color(0xFFBFC4C7), CircleShape)
                    .clickable {
                        camera?.let { active ->
                            val next = !focusLocked
                            if (applyCameraAfLock(active, next)) {
                                focusLocked = next
                                if (!next) runCatching { applyAutoFocus(active) }
                                CrashContextDiagnostics.recordUiEvent("AF_LOCK state=$next")
                            } else localizedToast(context, "Camera không hỗ trợ khóa nét AF-L.", Toast.LENGTH_SHORT).show()
                        }
                    },
                contentAlignment = Alignment.Center
            ) { Text("AF-L", color = Color(0xFF101214), fontSize = 8.sp, fontWeight = FontWeight.Bold) }
        }
    }
    val previewContent: @Composable (Modifier) -> Unit = { previewModifier ->
                    BoxWithConstraints(
                        previewModifier.background(Color.Transparent),
                        contentAlignment = Alignment.Center
                    ) {
                        // The outer slot is already ratio-fitted by lcdPreviewLayer.
                        // Retain the actual measured dimensions for diagnostics/progress overlays.
                        val frameWidth = maxWidth
                        val frameHeight = maxHeight
                        Box(
                            Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = previewOrientationAlpha.value }
                                .pointerInput(camera, mode) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            val down = event.changes.firstOrNull {
                                                it.pressed && !it.previousPressed
                                            }
                                            if (down != null) {
                                                android.util.Log.d(
                                                    "FUJI_AF_TOUCH",
                                                    "TOUCH_DISPATCH pass=Initial received=true " +
                                                        "screenPx=${down.position.x},${down.position.y}"
                                                )
                                            }
                                        }
                                    }
                                }
                                .pointerInput(camera, metering, mode) {
                                    detectTapGestures(
                                        onTap = { offset ->
                                            if (lcdDisplayMode == CameraLcdDisplayMode.CLEAN) {
                                                lcdDisplayMode = CameraLcdDisplayMode.STANDARD
                                                return@detectTapGestures
                                            }
                                            val active = camera ?: return@detectTapGestures
                                            val tapPoint = normalizedAfTapPoint(
                                                Offset(offset.x, offset.y),
                                                size.width,
                                                size.height
                                            )
                                            android.util.Log.i(
                                                "FUJI_AF_TOUCH",
                                                "TOUCH_DISPATCH received=true pass=Main screenPx=${offset.x},${offset.y} " +
                                                    "container=${size.width}x${size.height} " +
                                                    "preview=${previewView.width}x${previewView.height} " +
                                                    "tap=${tapPoint.x},${tapPoint.y} focusLocked=$focusLocked"
                                            )
                                            if (focusLocked) {
                                                invalidatePendingFocusLock(active)
                                                runCatching { active.cameraControl.cancelFocusAndMetering() }
                                                val aeUnlocked = applyCameraAfAeLock(active, locked = false)
                                                manualAfOverrideUntilMs = 0L
                                                centerAfStatus = 0
                                                android.util.Log.i(
                                                    "FUJI_AF",
                                                    "AF_LOCK_TOGGLE unlocked=true aeUnlockApplied=$aeUnlocked " +
                                                        "point=${tapPoint.x},${tapPoint.y}"
                                                )
                                            }
                                            if (mode == "Pro" && !touchAfEnabled) {
                                                android.util.Log.d("FUJI_AF_TOUCH", "TOUCH_AF_IGNORED mode=$mode enabled=$touchAfEnabled tap=${tapPoint.x},${tapPoint.y}")
                                                return@detectTapGestures
                                            }
                                            // TOUCH AF is explicit in Pro; the default Photo tap is inert.
                                            invalidatePendingFocusLock(active)
                                            manualAfOverrideUntilMs = manualAfOverrideDeadline(SystemClock.elapsedRealtime())
                                            android.util.Log.d(
                                                "FUJI_AF_OSD",
                                                "manualTapOverride=true faceBoxPresent=${faceTrackCenterState.value != null} " +
                                                    "point=${tapPoint.x},${tapPoint.y} " +
                                                    "preview=${previewView.width}x${previewView.height} " +
                                                    "cameraId=${activeCameraDetails?.id ?: "unknown"}"
                                            )
                                            val leftEye = faceLeftEyeCenterState.value
                                            val rightEye = faceRightEyeCenterState.value
                                            val leftEyeDistance = leftEye?.let {
                                                kotlin.math.abs(it.x - tapPoint.x) + kotlin.math.abs(it.y - tapPoint.y)
                                            } ?: Float.POSITIVE_INFINITY
                                            val rightEyeDistance = rightEye?.let {
                                                kotlin.math.abs(it.x - tapPoint.x) + kotlin.math.abs(it.y - tapPoint.y)
                                            } ?: Float.POSITIVE_INFINITY
                                            if (faceTrackingMode == "face_eye") {
                                                when {
                                                    leftEyeDistance <= 0.12f && leftEyeDistance <= rightEyeDistance -> {
                                                        primaryEyeSelector.forceSelect(PrimaryEyeSide.LEFT, SystemClock.elapsedRealtime())
                                                        faceEyeCenterState.value = leftEye
                                                        android.util.Log.d("FUJI_FACE_TRACK", "User selected left eye by tap")
                                                    }
                                                    rightEyeDistance <= 0.12f -> {
                                                        primaryEyeSelector.forceSelect(PrimaryEyeSide.RIGHT, SystemClock.elapsedRealtime())
                                                        faceEyeCenterState.value = rightEye
                                                        android.util.Log.d("FUJI_FACE_TRACK", "User selected right eye by tap")
                                                    }
                                                }
                                            }
                                            centerAfPoint = tapPoint
                                            preferredFaceCenter = digitalPreviewPointToCamera(tapPoint, digitalZoomCropScale)
                                            centerAfStatus = 0
                                            val focusRequestId = focusLockRequestGeneration
                                            if (manualFocus > 0f || milkyWayInfinityFocusEnabled) {
                                                manualFocus = 0f
                                                milkyWayInfinityFocusEnabled = false
                                                runCatching { applyAutoFocus(active) }
                                            }
                                            val afPointSize = CameraAfAreaSize.fromPreference(
                                                appPrefs.getString("af_area_size", "l")
                                            ).focusPointSize
                                            val cameraTapPoint = digitalPreviewPointToCamera(tapPoint, digitalZoomCropScale)
                                            val point = previewView.meteringPointFactory.createPoint(
                                                cameraTapPoint.x * previewView.width,
                                                cameraTapPoint.y * previewView.height,
                                                afPointSize
                                            )
                                            android.util.Log.d(
                                                "FUJI_AF_TRACE",
                                                "tapScreenPx=${offset.x},${offset.y} " +
                                                    "normalized=${tapPoint.x},${tapPoint.y} " +
                                                    "cameraNormalized=${cameraTapPoint.x},${cameraTapPoint.y} " +
                                                    "digitalCrop=$digitalZoomCropScale " +
                                                    "meteringPoint=${point.x},${point.y} size=$afPointSize"
                                            )
                                            val camera2Info = runCatching {
                                                Camera2CameraInfo.from(active.cameraInfo)
                                            }.getOrNull()
                                            val maxAfRegions = camera2Info?.getCameraCharacteristic(
                                                CameraCharacteristics.CONTROL_MAX_REGIONS_AF
                                            ) ?: 0
                                            val maxAeRegions = camera2Info?.getCameraCharacteristic(
                                                CameraCharacteristics.CONTROL_MAX_REGIONS_AE
                                            ) ?: 0
                                            android.util.Log.i(
                                                "FUJI_AF_TRACE",
                                                "REGIONS maxRegionsAF=$maxAfRegions maxRegionsAE=$maxAeRegions " +
                                                    "cameraId=${CameraKit.cameraIdOf(active) ?: "unknown"} " +
                                                    "sensorOrientation=${camera2Info?.getCameraCharacteristic(CameraCharacteristics.SENSOR_ORIENTATION)} " +
                                                    "lensFacing=${camera2Info?.getCameraCharacteristic(CameraCharacteristics.LENS_FACING)} " +
                                                    "display=${tapPoint.x},${tapPoint.y} " +
                                                    "cameraNormalized=${cameraTapPoint.x},${cameraTapPoint.y} " +
                                                    "meteringPoint=${point.x},${point.y}"
                                            )
                                            if (maxAfRegions <= 0) {
                                                applyAutoFocus(active)
                                                val triggerSent = triggerCamera2AfOnce(active)
                                                if (maxAeRegions > 0) {
                                                    val aeAction = FocusMeteringAction.Builder(
                                                        point,
                                                        FocusMeteringAction.FLAG_AE
                                                    ).disableAutoCancel().build()
                                                    val aeFuture = runCatching {
                                                        active.cameraControl.startFocusAndMetering(aeAction)
                                                    }.getOrNull()
                                                    if (aeFuture != null) {
                                                        aeFuture.addListener({
                                                            if (focusLockRequestGeneration != focusRequestId ||
                                                                camera !== active || manualAfOverrideUntilMs != Long.MAX_VALUE
                                                            ) return@addListener
                                                            val aeLockApplied = applyCameraAeLock(active, locked = true)
                                                            focusLocked = aeLockApplied
                                                            aeLocked = aeLockApplied
                                                            centerAfStatus = if (aeLockApplied) 1 else -1
                                                            if (!aeLockApplied) {
                                                                manualAfOverrideUntilMs = SystemClock.elapsedRealtime() + 700L
                                                            }
                                                            android.util.Log.w(
                                                                "FUJI_AF",
                                                                "AF_NO_REGIONS maxRegionsAF=0 triggerSent=$triggerSent " +
                                                                    "aeMeteringCompleted=true aeLockApplied=$aeLockApplied " +
                                                                    "AF_STATE=NOT_EXPOSED_BY_CAMERAX"
                                                            )
                                                        }, mainExecutor)
                                                        return@detectTapGestures
                                                    }
                                                }
                                                val aeLockApplied = applyCameraAeLock(active, locked = true)
                                                focusLocked = aeLockApplied
                                                aeLocked = aeLockApplied
                                                centerAfStatus = if (aeLockApplied) 1 else -1
                                                if (!aeLockApplied) {
                                                    manualAfOverrideUntilMs = SystemClock.elapsedRealtime() + 700L
                                                }
                                                android.util.Log.w(
                                                    "FUJI_AF",
                                                    "AF_NO_REGIONS maxRegionsAF=0 triggerSent=$triggerSent " +
                                                        "aeLockApplied=$aeLockApplied AF_STATE=NOT_EXPOSED_BY_CAMERAX"
                                                )
                                                return@detectTapGestures
                                            }
                                            var meteringFlags = FocusMeteringAction.FLAG_AF
                                            if (maxAeRegions > 0) {
                                                meteringFlags = meteringFlags or FocusMeteringAction.FLAG_AE
                                            }
                                            val action = FocusMeteringAction.Builder(
                                                point, meteringFlags
                                            ).disableAutoCancel().build()
                                            val focusFuture = runCatching {
                                                active.cameraControl.startFocusAndMetering(action)
                                            }.getOrElse { failure ->
                                                val triggerSent = triggerCamera2AfOnce(active)
                                                val aeLockApplied = applyCameraAeLock(active, locked = true)
                                                focusLocked = aeLockApplied
                                                aeLocked = aeLockApplied
                                                centerAfStatus = if (aeLockApplied) 1 else -1
                                                if (!aeLockApplied) {
                                                    manualAfOverrideUntilMs = SystemClock.elapsedRealtime() + 700L
                                                }
                                                android.util.Log.w(
                                                    "FUJI_AF",
                                                    "AF_CAMERA2_FALLBACK triggerSent=$triggerSent aeLockApplied=$aeLockApplied",
                                                    failure
                                                )
                                                scope.launch(Dispatchers.Main) {
                                                    withFrameNanos { }
                                                    withFrameNanos { }
                                                    if (focusLockRequestGeneration == focusRequestId &&
                                                        centerAfStatus == -1
                                                    ) {
                                                        centerAfStatus = 0
                                                    }
                                                }
                                                return@detectTapGestures
                                            }
                                            focusFuture.addListener({
                                                if (!shouldAcceptFocusRequestResult(
                                                        requestGeneration = focusRequestId,
                                                        currentGeneration = focusLockRequestGeneration,
                                                        requestedCenter = tapPoint,
                                                        currentCenter = centerAfPoint,
                                                        sameCamera = camera === active,
                                                        requestStillActive = manualAfOverrideUntilMs > SystemClock.elapsedRealtime()
                                                    )
                                                ) {
                                                    return@addListener
                                                }
                                                val focusSuccess = runCatching {
                                                    focusFuture.get().isFocusSuccessful
                                                }.getOrDefault(false)
                                                // A normal tap selects and focuses the AF point; it does not lock AF/AE.
                                                // AF-L/AE-L is reserved for the 500 ms long-press gesture below.
                                                focusLocked = false
                                                aeLocked = false
                                                centerAfStatus = if (focusSuccess) 1 else -1
                                                android.util.Log.i(
                                                    "FUJI_AF",
                                                    "AF_STATE=" + (if (focusSuccess) "FOCUSED" else "NOT_FOCUSED") +
                                                        " AF_LOCK=false AE_LOCK=false request=$focusRequestId"
                                                )
                                                if (!focusSuccess) {
                                                    scope.launch(Dispatchers.Main) {
                                                        withFrameNanos { }
                                                        withFrameNanos { }
                                                        if (focusLockRequestGeneration == focusRequestId &&
                                                            centerAfStatus == -1 && !focusLocked
                                                        ) {
                                                            centerAfStatus = 0
                                                        }
                                                    }
                                                }
                                            }, mainExecutor)
                                        },
                                        onLongPress = { offset ->
                                            if (mode != "Pro" || !touchAfEnabled) return@detectTapGestures
                                            val active = camera ?: return@detectTapGestures
                                            val tapPoint = normalizedAfTapPoint(
                                                Offset(offset.x, offset.y),
                                                size.width,
                                                size.height
                                            )
                                            val previewWidth = previewView.width
                                            val previewHeight = previewView.height
                                            if (previewWidth <= 0 || previewHeight <= 0) {
                                                android.util.Log.w("FUJI_AF", "AF_LONG_PRESS rejected: preview has no size")
                                                return@detectTapGestures
                                            }

                                            invalidatePendingFocusLock(active)
                                            centerAfPoint = tapPoint
                                            preferredFaceCenter = digitalPreviewPointToCamera(tapPoint, digitalZoomCropScale)
                                            centerAfStatus = 0
                                            manualAfOverrideUntilMs = manualAfOverrideDeadline(SystemClock.elapsedRealtime())

                                            val cameraPoint = digitalPreviewPointToCamera(tapPoint, digitalZoomCropScale)
                                            val pointSize = CameraAfAreaSize.fromPreference(
                                                appPrefs.getString("af_area_size", "l")
                                            ).focusPointSize
                                            val meteringPoint = previewView.meteringPointFactory.createPoint(
                                                cameraPoint.x * previewWidth,
                                                cameraPoint.y * previewHeight,
                                                pointSize
                                            )
                                            val camera2Info = runCatching {
                                                Camera2CameraInfo.from(active.cameraInfo)
                                            }.getOrNull()
                                            val maxAfRegions = camera2Info?.getCameraCharacteristic(
                                                CameraCharacteristics.CONTROL_MAX_REGIONS_AF
                                            ) ?: 0
                                            val maxAeRegions = camera2Info?.getCameraCharacteristic(
                                                CameraCharacteristics.CONTROL_MAX_REGIONS_AE
                                            ) ?: 0
                                            val flags = if (maxAfRegions > 0) FocusMeteringAction.FLAG_AF else 0
                                            val requestId = focusLockRequestGeneration
                                            android.util.Log.i(
                                                "FUJI_AF",
                                                "AF_LONG_PRESS screenPx=" + offset.x + "," + offset.y +
                                                    " normalized=" + tapPoint.x + "," + tapPoint.y +
                                                    " cameraNormalized=" + cameraPoint.x + "," + cameraPoint.y +
                                                    " maxAF=" + maxAfRegions + " maxAE=" + maxAeRegions + " flags=" + flags
                                            )

                                            if (maxAfRegions <= 0) {
                                                val triggerSent = triggerCamera2AfOnce(active)
                                                focusLocked = triggerSent
                                                aeLocked = false
                                                centerAfStatus = if (triggerSent) 1 else -1
                                                android.util.Log.i("FUJI_AF", "AF_LONG_PRESS sensorTrigger=$triggerSent; AF-only fallback")
                                                return@detectTapGestures
                                            }
                                            val action = FocusMeteringAction.Builder(meteringPoint, flags)
                                                .disableAutoCancel()
                                                .build()
                                            val future = runCatching {
                                                active.cameraControl.startFocusAndMetering(action)
                                            }.getOrNull()
                                            if (future == null) {
                                                centerAfStatus = -1
                                                android.util.Log.w("FUJI_AF", "AF_LONG_PRESS metering request rejected")
                                                return@detectTapGestures
                                            }
                                            future.addListener({
                                                if (focusLockRequestGeneration != requestId || camera !== active) {
                                                    return@addListener
                                                }
                                                val focusSuccess = runCatching {
                                                    future.get().isFocusSuccessful
                                                }.getOrDefault(false)
                                                focusLocked = focusSuccess
                                                aeLocked = false
                                                centerAfStatus = if (focusSuccess) 1 else -1
                                                android.util.Log.i(
                                                    "FUJI_AF",
                                                    "AF_LONG_PRESS_RESULT focusSuccess=" + focusSuccess +
                                                        " AF_LOCK=" + focusSuccess +
                                                        " AE_LOCK=false point=" + tapPoint.x + "," + tapPoint.y
                                                )
                                                if (!focusSuccess) {
                                                    scope.launch(Dispatchers.Main) {
                                                        withFrameNanos { }
                                                        withFrameNanos { }
                                                        if (focusLockRequestGeneration == requestId &&
                                                            centerAfStatus == -1 && !focusLocked
                                                        ) centerAfStatus = 0
                                                    }
                                                }
                                            }, mainExecutor)
                                        },
                                        onDoubleTap = {
                                            val active = camera ?: return@detectTapGestures
                                            invalidatePendingFocusLock(active)
                                            runCatching { active.cameraControl.cancelFocusAndMetering() }
                                            val aeUnlocked = applyCameraAeLock(active, locked = false)
                                            val center = Offset(0.5f, 0.5f)
                                            centerAfPoint = center
                                            preferredFaceCenter = digitalPreviewPointToCamera(center, digitalZoomCropScale)
                                            centerAfStatus = 0
                                            focusLocked = false
                                            aeLocked = false
                                            manualAfOverrideUntilMs = SystemClock.elapsedRealtime() + 700L
                                            applyAutoFocus(active)
                                            val previewWidth = previewView.width
                                            val previewHeight = previewView.height
                                            val cameraInfo = runCatching {
                                                Camera2CameraInfo.from(active.cameraInfo)
                                            }.getOrNull()
                                            val maxAfRegions = cameraInfo?.getCameraCharacteristic(
                                                CameraCharacteristics.CONTROL_MAX_REGIONS_AF
                                            ) ?: 0
                                            if (previewWidth > 0 && previewHeight > 0 && maxAfRegions > 0) {
                                                val point = previewView.meteringPointFactory.createPoint(
                                                    previewWidth * 0.5f,
                                                    previewHeight * 0.5f,
                                                    CameraAfAreaSize.fromPreference(
                                                        appPrefs.getString("af_area_size", "l")
                                                    ).focusPointSize
                                                )
                                                val action = FocusMeteringAction.Builder(
                                                    point,
                                                    FocusMeteringAction.FLAG_AF
                                                ).disableAutoCancel().build()
                                                val future = runCatching {
                                                    active.cameraControl.startFocusAndMetering(action)
                                                }.getOrNull()
                                                future?.addListener({
                                                    val success = runCatching { future.get().isFocusSuccessful }.getOrDefault(false)
                                                    if (camera === active && !focusLocked) {
                                                        centerAfStatus = if (success) 1 else -1
                                                        android.util.Log.i(
                                                            "FUJI_AF",
                                                            "DOUBLE_TAP_CENTRE_AF success=$success unlocked=true"
                                                        )
                                                    }
                                                }, mainExecutor)
                                            } else {
                                                triggerCamera2AfOnce(active)
                                            }
                                            android.util.Log.i(
                                                "FUJI_AF",
                                                "DOUBLE_TAP_RESET center=0.5,0.5 unlocked=true " +
                                                    "aeUnlockApplied=$aeUnlocked preview=${previewWidth}x${previewHeight} " +
                                                    "maxRegionsAF=$maxAfRegions"
                                            )
                                        }
                                    )
                                }
                        ) {
                            key(Unit) {
                                AndroidView(
                                    factory = { previewView },
                                    modifier = Modifier.fillMaxSize().onGloballyPositioned { coordinates ->
                                        val origin = coordinates.positionInRoot()
                                        previewBoundsText = "${origin.x.roundToInt()},${origin.y.roundToInt()},${(origin.x + coordinates.size.width).roundToInt()},${(origin.y + coordinates.size.height).roundToInt()}"
                                        val renderMethod = digitalZoomPreviewEffect.apply(
                                            previewView,
                                            digitalZoomCropScale.takeIf { it.isFinite() && it >= 1f } ?: 1f
                                        )
                                        val matrixValues = FloatArray(9)
                                        previewView.matrix.getValues(matrixValues)
                                        previewTransformText = String.format(
                                            Locale.US,
                                            "render=%s view=%dx%d scale=(%.4f,%.4f) translation=(%.2f,%.2f) matrix=[%.4f,%.4f,%.4f;%.4f,%.4f,%.4f;%.4f,%.4f,%.4f]",
                                            renderMethod,
                                            previewView.width,
                                            previewView.height,
                                            previewView.scaleX,
                                            previewView.scaleY,
                                            previewView.translationX,
                                            previewView.translationY,
                                            matrixValues[0], matrixValues[1], matrixValues[2],
                                            matrixValues[3], matrixValues[4], matrixValues[5],
                                            matrixValues[6], matrixValues[7], matrixValues[8]
                                        )
                                    }
                                )
                            }
                            frozenPreviewBitmap?.let { frozen ->
                                Image(
                                    bitmap = frozen,
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize()
                                        .blur(if (isProcessing) 10.dp else 0.dp)
                                        .graphicsLayer { alpha = frozenPreviewAlpha.value },
                                    contentScale = ContentScale.FillBounds
                                )
                            }
                            // LCD scanline texture is an optional display-only overlay. It is
                            // drawn above PreviewView and never enters ImageCapture or saved pixels.
                            if (lcdDisplayMode != CameraLcdDisplayMode.CLEAN &&
                                appPrefs.getBoolean("lcd_texture_overlay_enabled", false) &&
                                !appPrefs.getBoolean("simple_ui_mode_enabled", false)
                            ) {
                                Canvas(Modifier.fillMaxSize()) {
                                    val spacing = 4.dp.toPx()
                                    var scanY = 0f
                                    while (scanY < size.height) {
                                        drawLine(
                                            Color.White.copy(alpha = 0.018f),
                                            Offset(0f, scanY),
                                            Offset(size.width, scanY),
                                            strokeWidth = 0.5.dp.toPx()
                                        )
                                        scanY += spacing
                                    }
                                }
                            }
                            CameraShutterCurtain(
                                progress = shutterEffectProgress.asState(),
                                modifier = Modifier.fillMaxSize()
                            )
                            val manualAfReticleOverrideActive =
                                manualAfOverrideUntilMs > SystemClock.elapsedRealtime()
                            PixelOsdLayer(
                                modifier = Modifier.fillMaxSize().graphicsLayer { alpha = dispOsdAlpha.value },
                                frame = PixelOsdFrame(
                                    showPixelTexture = false,
                                    gridMode = "off",
                                    gridColor = "auto",
                                    gridOpacity = 50,
                                    showGrid = false,
                                    faceCenter = null,
                                    faceSize = null,
                                    eyeCenter = null,
                                    faceFocused = centerAfStatus == 1 &&
                                        !manualAfReticleOverrideActive &&
                                        manualFocus <= 0f && !milkyWayInfinityFocusEnabled,
                                    focusLocked = focusLocked && lcdDisplayMode != CameraLcdDisplayMode.CLEAN &&
                                        lcdDisplayMode != CameraLcdDisplayMode.LEVEL_GRID,
                                    centerAfPoint = null,
                                    centerAfStatus = 0,
                                    showManualAfReticle = false,
                                    centerAfScale = CameraAfAreaSize.fromPreference(
                                        appPrefs.getString("af_area_size", "l")
                                    ).pixelScale,
                                    manualFocusMode = (mode == "Pro" && proAfMode == "MF") ||
                                        manualFocus > 0f || milkyWayInfinityFocusEnabled,
                                    focusPoints = peakPoints,
                                    showLevel = false,
                                    horizonRollDegrees = 0f,
                                    showZebra = zebraOverlayEnabledState.value,
                                    zebraPoints = zebraPoints,
                                    showStatus = false,
                                    resolutionText = if (lunaNovaMode == "nova1") "60MP" else "FHD",
                                    previewFps = measuredPreviewFps.takeIf { it.isFinite() && it > 0f },
                                    previewFpsTarget = previewFpsTarget.takeIf { it.isFinite() && it > 0f },
                                    batteryPercent = batteryPercent,
                                    batteryCharging = batteryCharging,
                                    batteryLowBlinkOn = batteryLowBlinkOn,
                                    batteryLowRed = batteryWarningState.lowRed,
                                    batteryBlinking = batteryWarningState.blinking,
                                    batteryCrossed = batteryWarningState.crossed,
                                    showBatteryLowNotice = batteryWarningState.showLowNotice,
                                    showEvScale = false,
                                    evIndex = evIndex,
                                    evMinimumIndex = evRange?.lower ?: -9,
                                    evMaximumIndex = evRange?.upper ?: 9,
                                    evStepStops = evStep.takeIf { it > 0f } ?: (1f / 3f),
                                    evDisplayIndex = evDisplayIndex,
                                    showHistogram = false,
                                    histogram = emptyList(),
                                    isPro = lcdDisplayMode.showsProHud(mode == "Pro"),
                                    showProHud = false,
                                    afModeText = when {
                                        focusLocked -> "AF-L"
                                        mode == "Pro" && (manualFocus > 0f || milkyWayInfinityFocusEnabled) -> "MF"
                                        else -> "AF"
                                    },
                                    meteringText = when (metering) { 1 -> "M"; 2 -> "S"; else -> "C" },
                                    shutterText = shutterText,
                                    apertureText = (apertureValue.takeIf { it > 0f }
                                        ?: activeCameraDetails?.apertures?.minOrNull())
                                        ?.let { "F%.1f".format(Locale.US, it) } ?: "F--",
                                    isoText = isoText,
                                    dynamicRangeText = "",
                                    whiteBalanceText = toneText,
                                    filmSimulationText = activeFilter.takeIf { it != "None" }?.take(2)?.uppercase(Locale.US) ?: "",
                                    outputSizeLabel = if (lunaNovaMode == "nova1") "L" else "M",
                                    whiteBalanceKelvinText = if (manualColorTempEnabled) "${manualColorTemp}K" else "AUTO",
                                    touchAfEnabled = touchAfEnabled,
                                    manualExposure = manualExposure,
                                    manualWhiteBalance = manualColorTempEnabled,
                                    manualIso = manualIsoEnabled,
                                    manualShutter = manualShutterEnabled,
                                    adjustmentPanelVisible = proSel != null && mode == "Pro",
                                    selectedControl = when (proSel?.uppercase(Locale.US)) {
                                         "TV" -> "TV"
                                         "TONE" -> "WB"
                                         "FL" -> "FL"
                                         else -> proSel?.uppercase(Locale.US).orEmpty()
                                     },
                                    selectedControlProgress = if (proSel?.uppercase(Locale.US) == "FL") {
                                         val zoomState = camera?.cameraInfo?.zoomState?.value
                                         val minimumZoom = zoomState?.minZoomRatio ?: 1f
                                         val reportedMaximum = zoomState?.let {
                                             Camera2Info.cameraReportedZoomMax(activeCameraDetails, it.maxZoomRatio)
                                         } ?: 2f
                                         val assessment = Camera2Info.opticalZoomAssessment(
                                             activeCameraDetails,
                                             activePhysicalCameraDetails,
                                             camera2Inventory
                                         )
                                         val maximumZoom = maxTotalSelectableZoom(reportedMaximum, assessment)
                                             .coerceAtLeast(minimumZoom)
                                         logarithmicZoomPosition(zoomSel, minimumZoom, maximumZoom)
                                     } else cameraControlProgress(
                                         selectedControl = when (proSel?.uppercase(Locale.US)) {
                                             "TV" -> "TV"
                                             "TONE" -> "WB"
                                             else -> proSel?.uppercase(Locale.US).orEmpty()
                                         },
                                        evIndex = evDisplayIndex,
                                        evMinimumIndex = evRange?.lower ?: -9,
                                        evMaximumIndex = evRange?.upper ?: 9,
                                        shutterTimeNanos = latestCamera2ShutterNs.get(),
                                        isoValue = latestCamera2Iso.get(),
                                        manualFocusPosition = if (maxFocus > 0f) (manualFocus / maxFocus).coerceIn(0f, 1f) else 0.5f,
                                        whiteBalanceKelvin = manualColorTemp,
                                        manualFocusEnabled = manualFocus > 0f,
                                        manualWhiteBalanceEnabled = manualColorTempEnabled
                                    ),
                                    showProEv = proHudShowEv,
                                    showProShutter = proHudShowShutter,
                                    showProIso = proHudShowIso,
                                    showProFocus = proHudShowFocus,
                                    showProWhiteBalance = proHudShowWhiteBalance,
                                    pixelScaleMode = appPrefs.getString("osd_pixel_mode", "fine") ?: "fine"
                                ),
                                maxRefreshHz = when {
                                    appPrefs.getBoolean("simple_ui_mode_enabled", false) -> 30
                                    performanceMode -> 60
                                    else -> 120
                                },
                                performanceMode = performanceMode,
                                reducedMotion = dispReducedMotion,
                                onProControlTap = { selectedControl ->
                                    if (mode == "Pro") {
                                        proSel = if (proSel == selectedControl) null else selectedControl
                                    }
                                }
                            )

                            if (mode == "Pro" && proSel != null) {
                                val selectedPanel = proAdjustmentContent
                                Box(
                                    Modifier.align(Alignment.BottomCenter)
                                        .width(if (proSel == "ISO" || proSel == "Tv") 248.dp * designScale else 300.dp * designScale)
                                        .height(if (proSel == "ISO" || proSel == "Tv") 70.dp * designScale else 100.dp * designScale)
                                        .background(Color(0xE00B0B0B))
                                        .border(1.dp, Color(0xFF737B7D), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                ) {
                                    selectedPanel?.invoke(Modifier.fillMaxSize())
                                }
                            }
                            if (bracketCaptureActive) {
                                Text(
                                    "BRACKETING $bracketCompletedFrames",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp)
                                        .clip(RoundedCornerShape(8.dp)).background(Color(0xAA000000))
                                        .padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                            if (showMilkyWayAdvisor) {
                                Column(
                                    Modifier.align(Alignment.TopCenter).padding(top = 35.dp, start = 8.dp, end = 8.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xD91A1D24))
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        "MILKY WAY INTELLIGENCE · CẢNH TỐI",
                                        color = FujiSkin.orange,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "ISO ${recommendedStarIso?.toString() ?: "Auto"} · " +
                                            (recommendedStarShutterSeconds?.let {
                                                if (it >= 1f) String.format(Locale.US, "%.1fs", it)
                                                else "1/${(1f / it).roundToInt()}s"
                                            } ?: "Shutter Auto") +
                                            " · WB gợi ý 3,800K",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        modifier = Modifier.padding(top = 3.dp)
                                    )
                                    Text(
                                        if (manualSensorSupported) {
                                            "Tripod · nét vô cực · Astro Stack ×8 nếu Manual Sensor hỗ trợ"
                                        } else {
                                            "HAL không công bố Manual Sensor · chụp Auto riêng lẻ, Astro Stack không khả dụng"
                                        },
                                        color = CamColors.Sub,
                                        fontSize = 9.sp,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                    Text(
                                        "Gợi ý từ độ sáng preview và thông số ống kính; không đo được mây / trăng / ô nhiễm sáng.",
                                        color = CamColors.Sub,
                                        fontSize = 8.sp,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                    if (manualSensorSupported && recommendedStarIso != null &&
                                        recommendedStarShutterSeconds != null && shutterRange != null
                                    ) {
                                        Text(
                                            if (milkyWayStackEnabled) "TẮT MILKY WAY STACK ×8"
                                            else "ÁP DỤNG GỢI Ý + BẬT ASTRO STACK ×8",
                                            color = FujiSkin.orange,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(top = 7.dp).clickable {
                                                val active = camera
                                                if (milkyWayStackEnabled) {
                                                    milkyWayStackEnabled = false
                                                    manualIsoEnabled = false
                                                    manualShutterEnabled = false
                                                    manualExposure = false
                                                    manualColorTempEnabled = false
                                                    active?.let {
                                                        runCatching {
                                                            applyAutoExposure(it)
                                                            applyCameraAeLock(it, false)
                                                            applyAutoWhiteBalance(it)
                                                            if (manualFocus <= 0f && !focusLocked) applyAutoFocus(it)
                                                        }
                                                    }

                                                    localizedToast(context, "Đã tắt Milky Way Stack và trả phơi sáng về Auto.", Toast.LENGTH_SHORT).show()
                                                } else if (active == null) {
                                                    localizedToast(context, "Camera chưa sẵn sàng.", Toast.LENGTH_SHORT).show()
                                                } else {
                                                    val isoBounds = isoRange
                                                    val isoValue = if (isoBounds != null) {
                                                        recommendedStarIso.coerceIn(isoBounds.lower, isoBounds.upper)
                                                    } else recommendedStarIso
                                                    val exposureNs = clampCameraShutterExposureNs(
                                                        (recommendedStarShutterSeconds * 1_000_000_000f)
                                                            .toLong().coerceIn(shutterRange.lower, shutterRange.upper)
                                                    )
                                                    val applied = runCatching {
                                                        applyManualExposure(active, isoValue, exposureNs)
                                                        applyManualWhiteBalance(active, 3800)
                                                    }.isSuccess
                                                    if (applied) {
                                                        manualIso = isoValue
                                                        manualShutterNs = exposureNs
                                                        manualIsoEnabled = true
                                                        manualShutterEnabled = true
                                                        manualExposure = true
                                                        manualColorTemp = 3800
                                                        manualColorTempEnabled = true
                                                        milkyWayStackEnabled = true

                                                        localizedToast(
                                                            context,
                                                            "Đã áp dụng ISO $isoValue · ${shutterTimeLabel(exposureNs)}s · WB 3800K. Chụp 8 ảnh để căn chỉnh và giảm nhiễu.",
                                                            Toast.LENGTH_LONG
                                                        ).show()
                                                    } else {
                                                        localizedToast(context, "Không thể áp dụng Manual Sensor/WB trên camera này.", Toast.LENGTH_LONG).show()
                                                    }
                                                }
                                            }
                                        )
                                    } else {
                                        Text(
                                            "Astro Stack ×8 cần Manual Sensor, ISO và thời gian phơi sáng do Camera2 công bố.",
                                            color = CamColors.Sub,
                                            fontSize = 8.sp,
                                            modifier = Modifier.padding(top = 6.dp)
                                        )
                                    }
                                    if (manualInfinityFocusSupported) {
                                        Text(
                                            if (milkyWayInfinityFocusEnabled) "ĐANG KHÓA NÉT VÔ CỰC · CHẠM ĐỂ TRỞ VỀ AF"
                                            else "ĐẶT LẤY NÉT VÔ CỰC",
                                            color = FujiSkin.orange,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(top = 7.dp)
                                                .clickable {
                                                    val active = camera
                                                    if (active != null) {
                                                        if (milkyWayInfinityFocusEnabled) {
                                                            milkyWayInfinityFocusEnabled = false
                                                            runCatching { applyAutoFocus(active) }
                                                            localizedToast(context, "Đã trở về AF tự động.", Toast.LENGTH_SHORT).show()
                                                        } else {
                                                            val applied = runCatching { applyManualFocus(active, 0f) }.isSuccess
                                                            if (applied) {
                                                                manualFocus = 0f
                                                                milkyWayInfinityFocusEnabled = true
                                                                invalidatePendingFocusLock(camera)
                                                                localizedToast(context, "Đã đặt nét vô cực theo Camera2.", Toast.LENGTH_SHORT).show()
                                                            } else {
                                                                localizedToast(context, "Camera không chấp nhận lấy nét vô cực.", Toast.LENGTH_LONG).show()
                                                            }
                                                        }
                                                    }
                                                }
                                        )
                                    }
                                }
                            }

                            LensTransitionOverlay(
                                visible = lensTransitionVisible,
                                lensLabel = lensTransitionLabel,
                                performanceMode = performanceMode,
                                reducedMotion = dispReducedMotion,
                                modifier = Modifier.align(Alignment.Center)
                            )
                            // Histogram, battery, and AF state are rendered in the low-resolution pixel LCD layer.
                            if (!hasCam) {
                                Text(
                                    "NO SIGNAL\nCần cấp quyền Camera (chạm để cấp)",
                                    color = Color.White, textAlign = TextAlign.Center,
                                    modifier = Modifier.align(Alignment.Center)
                                        .animaTClickable { permissionLauncher.launch(Manifest.permission.CAMERA) }
                                )
                            }
                            val idleNovaEffect = cameraScreenVisible && lunaNovaMode != "off" && !isProcessing
                            if (cameraScreenVisible &&
                                ((previewFreezeVisible && previewFreezeEffect != "off") || idleNovaEffect)
                            ) {
                                CameraPreviewProcessingOverlay(
                                    modifier = Modifier.fillMaxSize(),
                                    mode = if (previewFreezeVisible) previewFreezeEffect else "nova",
                                    idleNovaEffect = idleNovaEffect,
                                    progressPercent = processingProgress,
                                    reducedMotion = dispReducedMotion,
                                    simpleMode = appPrefs.getBoolean("simple_ui_mode_enabled", false) || performanceModeState.value,
                                    holdSteady = multiFrameHoldActive || nightShotCaptureInProgress,
                                    activationProgress = novaActivationProgress.asState(),
                                    freezeAlpha = previewFreezeAlpha.asState(),
                                    effectPosition = previewEffectPosition.asState(),
                                    freezeVisible = previewFreezeVisible,
                                    completionBloom = previewEffectBloom,
                                    density = androidx.compose.ui.platform.LocalDensity.current.density,
                                    interactionSource = previewFreezeBlockInteraction
                                )
                            }
                            if (cameraScreenVisible && isProcessing && previewFreezeEffect != "off") {
                                val nightMode = previewFreezeEffect == "night"
                                val modeLabel = when {
                                    nightMode -> stringResource(R.string.mf_mode_night)
                                    lunaNovaMode == "nova1" -> "Luna Nova 1 · 60MP"
                                    else -> "Multi-frame"
                                }
                                val isCapturingMultiFrame = multiFrameHoldActive || nightShotCaptureInProgress
                                val phase = resolveMultiFrameStage(
                                    processingLabel = processingLabel,
                                    progressPercent = processingProgress,
                                    capturing = isCapturingMultiFrame
                                )
                                val labelLower = processingLabel.lowercase(Locale.ROOT)
                                val hasError = listOf("fail", "lỗi", "không thể", "incomplete")
                                    .any(labelLower::contains)
                                val stability = when {
                                    kotlin.math.abs(horizonRollDegreesState.floatValue) <= 0.5f -> 3
                                    kotlin.math.abs(horizonRollDegreesState.floatValue) <= 1.5f -> 2
                                    else -> 1
                                }
                                FujiMultiFrameProgressPill(
                                    state = MultiFrameProgressUiState(
                                        visible = true,
                                        modeLabel = modeLabel,
                                        stage = phase,
                                        progressPercent = processingProgress,
                                        capturedFrames = if (nightMode) {
                                            nightShotCapturedFrameCount
                                        } else {
                                            multiFrameCapturedFrames
                                        },
                                        targetFrames = if (nightMode) {
                                            nightShotTargetFrameCount
                                        } else {
                                            multiFrameTargetFrames
                                        },
                                        nightShot = nightMode,
                                        queueCount = if (nightMode && labelLower.contains("hàng đợi 2")) 2 else 0,
                                        holdSteady = isCapturingMultiFrame,
                                        stabilityBars = stability,
                                        elapsedSeconds = processingElapsedSeconds,
                                        batteryTemperatureC = measuredBatteryTempC,
                                        thermalStatus = thermalStatusCode,
                                        errorCode = if (hasError) stringResource(R.string.mf_error_short) else null,
                                        reducedMotion = dispReducedMotion,
                                        simpleMode = appPrefs.getBoolean("simple_ui_mode_enabled", false)
                                    ),
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .offset(y = frameHeight * 0.30f),
                                    maxWidth = frameWidth * 0.36f,
                                    maxHeight = frameHeight * 0.10f
                                )
                            }
                        }
                    }
    }

    proAdjustmentContent = { adjustmentModifier ->
        Column(adjustmentModifier) {
                        val selected = proSel
                        if (selected != null && mode == "Pro") {
                            when (selected) {
                                "EV" -> {
                                    val range = evRange
                                    if (range != null && range.upper > range.lower) {
                                        val span = (range.upper - range.lower).coerceAtLeast(1)
                                        FujiScale(
                                            label = "EV",
                                            valueText = evText,
                                            position = ((evIndex - range.lower).toFloat() / span).coerceIn(0f, 1f),
                                            auto = false,
                                            lowLabel = "%.1f".format(Locale.US, range.lower * evStep),
                                            highLabel = "+%.1f".format(Locale.US, range.upper * evStep),
                                            stepFraction = 1f / span,
                                            onPositionChange = { fraction ->
                                                val value = (range.lower + fraction * span).roundToInt()
                                                queueEvCommand(value)
                                            },
                                            onPositionCommit = { commitEvCommand() },
                                            onBack = { proSel = null },
                                            onAuto = {
                                                evCommandJob?.cancel()
                                                evCommandJob = null
                                                camera?.let { active ->
                                                    runCatching { applyAutoExposure(active) }
                                                }
                                                queueEvCommand(0)
                                                commitEvCommand()
                                            }
                                        )
                                    } else {
                                        Text(
                                            "EV không được hỗ trợ",
                                            color = CamColors.Sub,
                                            fontSize = 11.sp,
                                            fontFamily = FujiTypography.uiFont
                                        )
                                    }
                                }

                                "ISO" -> {
                                    val range = isoRange
                                    if (manualSensorSupported && range != null && range.upper >= range.lower) {
                                        val lo = range.lower.coerceAtLeast(1)
                                        val hi = range.upper.coerceAtMost(2400).coerceAtLeast(lo)
                                        val logSpan = if (hi > lo) ln(hi.toDouble() / lo) else 0.0
                                        val steps = if (logSpan > 0.0) {
                                            (logSpan / ln(2.0) * 3.0).roundToInt().coerceAtLeast(1)
                                        } else 1
                                        val isoPosition = if (logSpan > 0.0) {
                                            (ln(manualIso.coerceIn(lo, hi).toDouble() / lo) / logSpan).toFloat()
                                        } else 0.5f
                                        FujiScale(
                                            label = "ISO",
                                            valueText = if (manualIsoEnabled) manualIso.toString() else latestCamera2Iso.get().toString(),
                                            position = isoPosition,
                                            auto = !manualIsoEnabled,
                                            lowLabel = lo.toString(),
                                            highLabel = hi.toString(),
                                            stepFraction = 1f / steps,
                                            onPositionChange = { fraction -> queueManualIsoFraction(fraction) },
                                            onPositionCommit = { commitManualSensorCommand() },
                                            compact = true,
                                            onBack = { proSel = null },
                                        onAuto = {
                                                val keepManualShutter = manualShutterEnabled
                                                manualIsoEnabled = false
                                                manualExposure = keepManualShutter
                                                camera?.let { active ->
                                                    runCatching {
                                                        applyCameraExposureState(
                                                            active,
                                                            false,
                                                            keepManualShutter,
                                                            manualIso,
                                                            manualShutterNs,
                                                            latestCamera2Iso.get(),
                                                            latestCamera2ShutterNs.get()
                                                        )
                                                    }
                                                }
                                            }
                                        )
                                    } else {
                                        Text(
                                            "ISO thủ công không được hỗ trợ",
                                            color = CamColors.Sub,
                                            fontSize = 11.sp,
                                            fontFamily = FujiTypography.uiFont
                                        )
                                    }
                                }

                                "Tv" -> {
                                    val range = shutterRange
                                    if (manualSensorSupported && range != null && range.upper > range.lower) {
                                        val lo = range.lower
                                        val hi = range.upper.coerceAtLeast(lo)
                                        val fraction = shutterFraction(
                                            manualShutterNs.coerceIn(lo, hi),
                                            lo,
                                            hi
                                        )
                                        val steps = (ln(hi.toDouble() / lo.toDouble()) / ln(2.0) * 3.0)
                                            .roundToInt().coerceAtLeast(1)
                                        FujiScale(
                                            label = "Tv",
                                            valueText = if (manualShutterEnabled) shutterText else shutterText,
                                            position = fraction,
                                            auto = !manualShutterEnabled,
                                            lowLabel = shutterTimeLabel(lo),
                                            highLabel = shutterTimeLabel(hi),
                                            stepFraction = 1f / steps,
                                            onPositionChange = { next -> queueManualShutterFraction(next) },
                                            onPositionCommit = { commitManualSensorCommand() },
                                            compact = true,
                                            onBack = { proSel = null },
                                        onAuto = {
                                                val keepManualIso = manualIsoEnabled
                                                manualShutterEnabled = false
                                                manualExposure = keepManualIso
                                                camera?.let { active ->
                                                    runCatching {
                                                        applyCameraExposureState(
                                                            active,
                                                            keepManualIso,
                                                            false,
                                                            manualIso,
                                                            manualShutterNs,
                                                            latestCamera2Iso.get(),
                                                            latestCamera2ShutterNs.get()
                                                        )
                                                    }
                                                }
                                            }
                                        )
                                    } else {
                                        Text(
                                            "Tv thủ công không được hỗ trợ",
                                            color = CamColors.Sub,
                                            fontSize = 11.sp,
                                            fontFamily = FujiTypography.uiFont
                                        )
                                    }
                                }

                                "AF" -> {
                                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                        FujiChip(
                                            "CHẠM LẤY NÉT",
                                            touchAfEnabled,
                                            {
                                                touchAfEnabled = !touchAfEnabled
                                                if (!touchAfEnabled) {
                                                    centerAfPoint = Offset(0.5f, 0.5f)
                                                    preferredFaceCenter = null
                                                    invalidatePendingFocusLock(camera)
                                                    centerAfStatus = 0
                                                }
                                                android.util.Log.i("FUJI_AF_TOUCH", "TOUCH_AF enabled=$touchAfEnabled")
                                            },
                                            Modifier.fillMaxWidth().height(32.dp)
                                        )
                                        FujiChip(
                                            "TỰ ĐỘNG",
                                            manualFocus <= 0f && !milkyWayInfinityFocusEnabled,
                                            {
                                                manualFocus = 0f
                                                milkyWayInfinityFocusEnabled = false
                                                selectProAfMode("AF-S")
                                                camera?.let { active -> runCatching { applyAutoFocus(active) } }
                                            },
                                            Modifier.fillMaxWidth().height(32.dp)
                                        )
                                        if (maxFocus > 0f &&
                                            availableAfModes?.contains(CameraCharacteristics.CONTROL_AF_MODE_OFF) == true
                                        ) {
                                            FujiScale(
                                                label = "Nét",
                                                valueText = if (manualFocus > 0f) "%.1fD".format(Locale.US, manualFocus) else "∞",
                                                position = (manualFocus / maxFocus).coerceIn(0f, 1f),
                                                auto = manualFocus <= 0f && !milkyWayInfinityFocusEnabled,
                                                lowLabel = "GẦN",
                                                highLabel = "∞",
                                                stepFraction = 0.01f,
                                                onPositionChange = { fraction ->
                                                    manualFocus = fraction * maxFocus
                                                    proAfMode = "MF"
                                                    appPrefs.edit().putString("pro_af_mode", "MF").apply()
                                                    milkyWayInfinityFocusEnabled = false
                                                    invalidatePendingFocusLock(camera)
                                                    camera?.let { active ->
                                                        runCatching { applyManualFocus(active, manualFocus) }
                                                    }
                                                },
                                                onBack = { proSel = null },
                                                onAuto = {
                                                    manualFocus = 0f
                                                    milkyWayInfinityFocusEnabled = false
                                                    selectProAfMode("AF-S")
                                                    camera?.let { active -> runCatching { applyAutoFocus(active) } }
                                                }
                                            )
                                        } else {
                                            Text(
                                                localizedUiText(context, "Camera không công bố khả năng lấy nét tay."),
                                                color = CamColors.Sub,
                                                fontSize = 10.sp,
                                                fontFamily = FujiTypography.uiFont
                                            )
                                        }
                                    }
                                }

                                "FL" -> {
                                    val zoomState = camera?.cameraInfo?.zoomState?.value
                                    val minimumZoom = zoomState?.minZoomRatio ?: 1f
                                    val cameraReportedMaximum = zoomState?.let { state ->
                                        Camera2Info.cameraReportedZoomMax(activeCameraDetails, state.maxZoomRatio)
                                    } ?: 2f
                                    val assessment = Camera2Info.opticalZoomAssessment(
                                        activeCameraDetails,
                                        activePhysicalCameraDetails,
                                        camera2Inventory
                                    )
                                    val maximumZoom = maxTotalSelectableZoom(cameraReportedMaximum, assessment)
                                        .coerceAtLeast(minimumZoom)
                                    FujiScale(
                                        label = "FL",
                                        valueText = focalLengthText,
                                        position = logarithmicZoomPosition(zoomSel, minimumZoom, maximumZoom),
                                        auto = false,
                                        lowLabel = mainEquivalentFocal?.let { "${(it * minimumZoom).roundToInt()}mm" } ?: "--mm",
                                        highLabel = mainEquivalentFocal?.let { "${(it * maximumZoom).roundToInt()}mm" } ?: "--mm",
                                        stepFraction = 0.01f,
                                        onInteractionChange = { active ->
                                            if (active) beginZoomBarInteraction()
                                            else finishZoomBarInteractionSoon()
                                        },
                                        onPositionChange = { fraction ->
                                            val requested = minimumZoom * exp(
                                                ln(maximumZoom / minimumZoom) * fraction.coerceIn(0f, 1f)
                                            )
                                            val plan = resolveZoomExecutionPlan(
                                                requestedZoomRatio = requested,
                                                minimumCameraRatio = minimumZoom,
                                                cameraReportedMaximum = cameraReportedMaximum,
                                                assessment = assessment
                                            )
                                            val active = camera
                                            val routeAndReady = active?.let {
                                                syncIndependentZoomCameraRoute(plan.effectiveZoomRatio, it)
                                            }
                                            val independentRoute = routeAndReady?.first
                                            val routeReady = routeAndReady?.second ?: false
                                            val requestedCameraRatio = independentRoute?.cameraControlZoomRatio
                                                ?: plan.cameraControlZoomRatio
                                            val requestedCropRatio = independentRoute?.digitalCropRatio
                                                ?: plan.digitalCropRatio
                                            zoomSel = plan.effectiveZoomRatio
                                            zoomBarDrawRatio.floatValue = plan.effectiveZoomRatio
                                            actualZoomRatio = plan.effectiveZoomRatio
                                            digitalZoomCropScale = requestedCropRatio
                                            zoomInteractionGeneration[0]++
                                            if (active != null && routeReady) {
                                                runCatching {
                                                    applyCameraZoomRatio(
                                                        camera = active,
                                                        requestedRatio = requestedCameraRatio,
                                                        cameraXMinimum = minimumZoom,
                                                        cameraXMaximum = zoomState?.maxZoomRatio ?: cameraReportedMaximum,
                                                        camera2Minimum = activeCameraDetails?.controlZoomRatioMin,
                                                        camera2Maximum = activeCameraDetails?.controlZoomRatioMax
                                                    )
                                                }.onFailure {
                                                    android.util.Log.w("FUJI_PRO_FL", "Zoom request clamped to camera range", it)
                                                }
                                            }
                                            appPrefs.edit().putFloat("camera_zoom_ratio", plan.effectiveZoomRatio).apply()
                                        },
                                        onBack = { proSel = null },
                                        onAuto = {
                                            val requested = 1f.coerceIn(minimumZoom, maximumZoom)
                                            val plan = resolveZoomExecutionPlan(
                                                requestedZoomRatio = requested,
                                                minimumCameraRatio = minimumZoom,
                                                cameraReportedMaximum = cameraReportedMaximum,
                                                assessment = assessment
                                            )
                                            val active = camera
                                            val routeAndReady = active?.let {
                                                syncIndependentZoomCameraRoute(plan.effectiveZoomRatio, it)
                                            }
                                            val independentRoute = routeAndReady?.first
                                            val routeReady = routeAndReady?.second ?: false
                                            val requestedCameraRatio = independentRoute?.cameraControlZoomRatio
                                                ?: plan.cameraControlZoomRatio
                                            val requestedCropRatio = independentRoute?.digitalCropRatio
                                                ?: plan.digitalCropRatio
                                            zoomSel = plan.effectiveZoomRatio
                                            zoomBarDrawRatio.floatValue = plan.effectiveZoomRatio
                                            actualZoomRatio = plan.effectiveZoomRatio
                                            digitalZoomCropScale = requestedCropRatio
                                            if (active != null && routeReady) {
                                                runCatching {
                                                    applyCameraZoomRatio(
                                                        camera = active,
                                                        requestedRatio = requestedCameraRatio,
                                                        cameraXMinimum = minimumZoom,
                                                        cameraXMaximum = zoomState?.maxZoomRatio ?: cameraReportedMaximum,
                                                        camera2Minimum = activeCameraDetails?.controlZoomRatioMin,
                                                        camera2Maximum = activeCameraDetails?.controlZoomRatioMax
                                                    )
                                                }
                                            }
                                            appPrefs.edit().putFloat("camera_zoom_ratio", plan.effectiveZoomRatio).apply()
                                        }
                                    )
                                }

                                "Tone" -> {
                                    val minKelvin = 2500
                                    val maxKelvin = 10000
                                    FujiScale(
                                        label = "WB",
                                        valueText = if (manualColorTempEnabled) "${manualColorTemp}K" else toneText,
                                        position = ((manualColorTemp - minKelvin).toFloat() /
                                            (maxKelvin - minKelvin)).coerceIn(0f, 1f),
                                        auto = !manualColorTempEnabled,
                                        lowLabel = "2500K",
                                        highLabel = "10000K",
                                        stepFraction = 100f / (maxKelvin - minKelvin),
                                        onPositionChange = { fraction ->
                                            manualColorTemp = (
                                                minKelvin + (fraction * (maxKelvin - minKelvin) / 100f).roundToInt() * 100
                                            ).coerceIn(minKelvin, maxKelvin)
                                            manualColorTempEnabled = true
                                            camera?.let { active ->
                                                runCatching { applyManualWhiteBalance(active, manualColorTemp) }
                                            }
                                        },
                                        onBack = { proSel = null },
                                        onAuto = {
                                            manualColorTempEnabled = false
                                            camera?.let { active -> runCatching { applyAutoWhiteBalance(active) } }
                                        }
                                    )
                                }
                            }
                        }
        }
    }

    val controlsContent: @Composable (Modifier) -> Unit = { controlsModifier ->
        Column(controlsModifier) {
                        if (mode == "Pro") {
                            val proItems = listOf(
                                Triple("EV", evText, "EV"),
                                Triple("Tv", shutterText, "Tv"),
                                Triple("ISO", isoText, "ISO"),
                                Triple("AF", if (proAfMode == "MF" && manualFocus > 0f) "%.1fD".format(Locale.US, manualFocus) else afText, "AF"),
                                Triple("Tone", toneText, "WB"),
                                Triple("FL", focalLengthText, "FL")
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                proItems.forEach { (key, value, label) ->
                                    val active = proSel == key
                                    Column(
                                        Modifier.weight(1f).clip(RoundedCornerShape(2.dp)).background(Color(0xFF080C0D))
                                            .border(0.8.dp, if (active) FujiSkin.orange else Color(0xFF354247), RoundedCornerShape(2.dp))
                                            .animaTClickable {
                                                if (key == "AUTO") {
                                                    manualExposure = false
                                                    manualIsoEnabled = false
                                                    manualShutterEnabled = false
                                                    manualColorTempEnabled = false
                                                    manualFocus = 0f
                                                    milkyWayInfinityFocusEnabled = false
                                                    invalidatePendingFocusLock(camera)
                                                    evIndex = 0

                                                    camera?.let { c ->
                                                        runCatching {
                                                            // Restore the requested controls individually; a global clear also
                                                            // reset zoom and camera metadata requests unrelated to this Pro reset.
                                                            applyAutoExposure(c)
                                                            applyCameraAeLock(c, false)
                                                            c.cameraControl.setExposureCompensationIndex(0)
                                                            applyAutoFocus(c)
                                                            applyAutoWhiteBalance(c)
                                                        }
                                                    }
                                                    proSel = null
                                                } else {
                                                    if (key == "EV" && manualExposure) {
                                                        manualIsoEnabled = false
                                                        manualShutterEnabled = false
                                                        manualExposure = false

                                                        camera?.let { active ->
                                                            runCatching {
                                                                applyAutoExposure(active)
                                                                active.cameraControl.setExposureCompensationIndex(evIndex)
                                                            }
                                                        }
                                                    }
                                                    if (key == "AF" && manualFocus > 0f) {
                                                        manualFocus = 0f
                                                        milkyWayInfinityFocusEnabled = false
                                                        invalidatePendingFocusLock(camera)
                                                        camera?.let { runCatching { applyAutoFocus(it) } }
                                                    }
                                                    proSel = if (active) null else key
                                                }
                                            }.padding(vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(value, color = if (active) FujiSkin.orange else FujiSkin.lcdGreen,
                                            fontFamily = FujiTypography.composeFamily(androidx.compose.ui.platform.LocalContext.current),
                                            fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
                                        Text(label, color = FujiSkin.muted, fontSize = 8.sp, letterSpacing = 0.7.sp)
                                    }
                                }
                            }
                        } else if (mode == "Pro" && nightShotMode != "off") {
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    if (nightShotMode == "night") "NightShotMode" else "Star Trails",
                                    color = FujiSkin.orange,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                                Spacer(Modifier.weight(1f))
                                Text(
                                    if (nightShotMode == "night") "AUTO · EV 0.0 · MULTI-FRAME"
                                    else "${starTrailExposureSeconds}s · ISO 800 · EV 0.0",
                                    color = CamColors.Sub,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.sp
                                )
                            }
                        } else {
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text("EV", color = FujiSkin.orange, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                val range = evRange
                                FujiKey(
                                    "−",
                                    onClick = {
                                        if (range != null) {
                                            val next = (evIndex - 1).coerceIn(range.lower, range.upper)
                                            applyEvCommandNow(next, persist = true)
                                        }
                                    },
                                    modifier = Modifier.width(34.dp),
                                    enabled = range != null && evIndex > range.lower
                                )
                                Text(
                                    if (range != null) evText else localizedUiText(context, "EV N/A"),
                                    color = CamColors.TextColor,
                                    fontFamily = FujiTypography.composeFamily(androidx.compose.ui.platform.LocalContext.current),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    modifier = Modifier.weight(1f),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                FujiKey(
                                    "+",
                                    onClick = {
                                        if (range != null) {
                                            val next = (evIndex + 1).coerceIn(range.lower, range.upper)
                                            applyEvCommandNow(next, persist = true)
                                        }
                                    },
                                    modifier = Modifier.width(34.dp),
                                    enabled = range != null && evIndex < range.upper
                                )
                                FujiKey(
                                    "0",
                                    onClick = {
                                        applyEvCommandNow(0, persist = true)
                                    },
                                    modifier = Modifier.width(34.dp)
                                )
                            }
                        }
            

        }
    }


    val leftHardwareContent: @Composable (Modifier) -> Unit = { sideModifier ->
        val panelShell = Modifier
            .padding(2.dp * designScale)
            .shadow(6.dp * designScale, RoundedCornerShape(20.dp * designScale))
            .clip(RoundedCornerShape(20.dp * designScale))
            .background(if (lightUi) Color(0xDDE6E6E6) else Color(0xB81C1E20))
            .border(1.dp * designScale, if (lightUi) Color(0xFF777777) else FujiCameraDesign.stroke, RoundedCornerShape(20.dp * designScale))

        val albumButton: @Composable (Modifier) -> Unit = { keyModifier ->
            Box(
                keyModifier.clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF17191B))
                    .border(1.dp, FujiCameraDesign.stroke, RoundedCornerShape(10.dp))
                    .animaTClickable {
                        CrashContextDiagnostics.recordUiEvent("ALBUM_BUTTON_TAP")
                        onOpenAlbum(lastUri)
                    },
                contentAlignment = Alignment.Center
            ) {
                val latest = thumb
                if (latest != null) {
                    Image(latest, "Ảnh vừa chụp", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    FujiIconGlyph("image", Modifier.size(28.dp), Color.White)
                }
                Box(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                        .background(Color(0x99000000)).padding(vertical = 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Album", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        val filterButton: @Composable (Modifier) -> Unit = { keyModifier ->
            FujiCameraKey(
                stringResource(R.string.camera_filter),
                modifier = keyModifier,
                icon = "film",
                selected = filterDialogVisible || activeFilter != "None",
                scale = designScale
            ) {
                activeFilter = appPrefs.getString("selected_filter", activeFilter) ?: activeFilter
                filterDialogVisible = !filterDialogVisible
            }
        }
        val settingsButton: @Composable (Modifier) -> Unit = { keyModifier ->
            FujiCameraKey(
                stringResource(R.string.camera_settings),
                modifier = keyModifier,
                icon = "menu",
                scale = designScale
            ) { onOpenSettings() }
        }
        if (isLandscape) {
            Column(
                sideModifier.fillMaxSize().then(panelShell)
                    .padding(horizontal = 2.dp * designScale, vertical = 5.dp * designScale),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(7.dp * designScale)
            ) {
                albumButton(Modifier.size(Tuning.CAMERA_SIDE_KEY_WIDTH_DP.dp * designScale, 66.dp * designScale))
                filterButton(Modifier.size(Tuning.CAMERA_SIDE_KEY_WIDTH_DP.dp * designScale, 66.dp * designScale))
                settingsButton(Modifier.size(Tuning.CAMERA_SIDE_KEY_WIDTH_DP.dp * designScale, 66.dp * designScale))
                Spacer(Modifier.weight(1f))
            }
        } else {
            Spacer(sideModifier.height(0.dp))
        }
    }

    val rightHardwareContent: @Composable (Modifier) -> Unit = { sideModifier ->
        val zoomState = camera?.cameraInfo?.zoomState?.value
        val minZoom = zoomState?.minZoomRatio ?: 1f
        val reportedMax = Camera2Info.cameraReportedZoomMax(activeCameraDetails, zoomState?.maxZoomRatio ?: 1f)
        val maxZoom = maxTotalSelectableZoom(
            reportedMax,
            Camera2Info.opticalZoomAssessment(activeCameraDetails, activePhysicalCameraDetails, camera2Inventory)
        ).coerceAtLeast(minZoom)
        val evMinimum = evRange?.lower ?: 0
        val evMaximum = evRange?.upper ?: 0
        val safeIsoLow = isoRange?.lower?.coerceAtLeast(1) ?: 50
        val safeIsoHigh = isoRange?.upper?.coerceAtLeast(safeIsoLow) ?: 2400
        val displayedIso = if (manualIsoEnabled) manualIso else latestCamera2Iso.get()
        val isoFraction = if (safeIsoHigh > safeIsoLow) {
            (ln(displayedIso.coerceIn(safeIsoLow, safeIsoHigh).toDouble() / safeIsoLow) /
                ln(safeIsoHigh.toDouble() / safeIsoLow)).toFloat().coerceIn(0f, 1f)
        } else 0.5f
        val currentShutterNs = if (manualShutterEnabled) {
            clampCameraShutterExposureNs(manualShutterNs)
        } else latestCamera2ShutterNs.get()
        val shutterFraction = shutterRange?.let { range ->
            if (range.upper > range.lower && range.lower > 0L) {
                (ln(currentShutterNs.coerceIn(range.lower, range.upper).toDouble() / range.lower) /
                    ln(range.upper.toDouble() / range.lower)).toFloat().coerceIn(0f, 1f)
            } else 0.5f
        } ?: 0.5f
        val kelvinFraction = ((manualColorTemp - 2000) / 8000f).coerceIn(0f, 1f)
        val panel = if (lightUi) Color(0xFFE0E0E0) else Color(0xFF777777)
        val foreground = if (lightUi) Color(0xFF171717) else Color.White
        val subForeground = if (lightUi) Color(0xFF444444) else Color(0xFFE3E3E3)
        val stroke = if (lightUi) Color(0xFF8D8D8D) else Color(0xFF55585A)

        Column(
            sideModifier.fillMaxSize()
                .padding(horizontal = 5.dp * designScale, vertical = 5.dp * designScale),
            verticalArrangement = Arrangement.spacedBy(6.dp * designScale)
        ) {
            Row(
                Modifier.fillMaxWidth().weight(0.57f).clip(RoundedCornerShape(18.dp * designScale))
                    .background(panel)
                    .border(1.dp * designScale, stroke, RoundedCornerShape(18.dp * designScale))
                    .padding(7.dp * designScale),
                horizontalArrangement = Arrangement.spacedBy(7.dp * designScale)
            ) {
                Column(
                    Modifier.weight(0.57f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(2.dp * designScale)
                ) {
                    Camera310ValueSlider(
                        "SS",
                        shutterText,
                        shutterFraction,
                        enabled = manualSensorAdjustmentsAllowed && shutterRange != null,
                        lightMode = lightUi,
                        onValueChange = { queueManualShutterFraction(it) },
                        onValueChangeFinished = { commitManualSensorCommand() }
                    )
                    Camera310ValueSlider(
                        "ISO",
                        isoText,
                        isoFraction,
                        enabled = manualSensorAdjustmentsAllowed && isoRange != null,
                        lightMode = lightUi,
                        onValueChange = { queueManualIsoFraction(it) },
                        onValueChangeFinished = { commitManualSensorCommand() }
                    )
                    Camera310ValueSlider(
                        "K",
                        if (manualColorTempEnabled) "${manualColorTemp}K" else "AUTO",
                        kelvinFraction,
                        enabled = manualSensorAdjustmentsAllowed,
                        lightMode = lightUi,
                        onValueChange = {
                            if (manualSensorAdjustmentsAllowed) {
                                manualColorTempEnabled = true
                                manualColorTemp = (2000 + (it * 8000f).roundToInt()).coerceIn(2000, 10000)
                                camera?.let { active -> runCatching { applyManualWhiteBalance(active, manualColorTemp) } }
                            }
                        },
                        onValueChangeFinished = {
                            if (manualSensorAdjustmentsAllowed) {
                                appPrefs.edit().putBoolean("pro_manual_wb_enabled", true)
                                    .putInt("pro_manual_wb_kelvin", manualColorTemp).apply()
                            }
                        }
                    )
                    Row(
                        Modifier.fillMaxWidth().height(27.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("EV", color = foreground, fontSize = 10.sp * designScale, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(4.dp * designScale))
                        Text(evText, color = foreground, fontSize = 13.sp * designScale, fontWeight = FontWeight.ExtraBold)
                    }
                    FujiEvRuler(
                        position = if (evMaximum > evMinimum) (evIndex - evMinimum).toFloat() / (evMaximum - evMinimum) else 0.5f,
                        minimum = evMinimum,
                        maximum = evMaximum,
                        heightDp = 25.dp * designScale,
                        scale = designScale,
                        positionState = evDragPositionState,
                        onPositionCommit = { commitEvCommand() },
                        onPositionChange = { next -> queueEvCommand(next) }
                    )
                }
                Column(
                    Modifier.weight(0.43f).fillMaxHeight()
                        .clip(RoundedCornerShape(15.dp * designScale))
                        .background(if (lightUi) Color(0xFFF8F8F8) else Color(0xFF282A2C))
                        .border(1.dp * designScale, if (lightUi) Color(0xFF8C8C8C) else Color(0xFF121314), RoundedCornerShape(15.dp * designScale))
                        .padding(6.dp * designScale),
                    verticalArrangement = Arrangement.spacedBy(4.dp * designScale)
                ) {
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = filterDialogVisible,
                            modifier = Modifier.fillMaxSize(),
                            enter = fadeIn(tween(170, delayMillis = 120)),
                            exit = fadeOut(tween(120))
                        ) {
                            Camera310FilterDropdown(
                                visible = true,
                                presets = camera310FilterPresets,
                                activeFilter = activeFilter,
                                lightMode = lightUi,
                                modifier = Modifier.fillMaxSize(),
                                onDismiss = { filterDialogVisible = false },
                                onSelect = { selected ->
                                    val nextFilter = if (
                                        selected != "None" && activeFilter.equals(selected, ignoreCase = true)
                                    ) "None" else selected
                                    activeFilter = nextFilter
                                    appPrefs.edit().putString("selected_filter", nextFilter).apply()
                                    filterDialogVisible = false
                                    CrashContextDiagnostics.recordUiEvent("PREVIEW_FILTER_REQUESTED id=$nextFilter")
                                }
                            )
                        }
                        androidx.compose.animation.AnimatedVisibility(
                            visible = !filterDialogVisible,
                            modifier = Modifier.fillMaxSize(),
                            enter = fadeIn(tween(180, delayMillis = 120)),
                            exit = fadeOut(tween(120))
                        ) {
                            Column(
                                Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(4.dp * designScale)
                            ) {
                                Text(
                                    if (lunaNovaMode == "off") "PRO CAMERA" else "LUNA NOVA 1 · 60MP",
                                    color = foreground,
                                    fontSize = 12.sp * designScale,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = Fuji310Font,
                                    maxLines = 1
                                )
                                Text(
                                    "NHIỆT ĐỘ  ${if (measuredBatteryTempC >= 0) measuredBatteryTempC.toString() + "°C" else "--"}",
                                    color = subForeground,
                                    fontSize = 10.sp * designScale,
                                    fontFamily = Fuji310Font
                                )
                                val miniOutputQuality = if (lunaNovaMode == "nova1") "60MP" else imageQuality.uppercase(Locale.US)
                                val miniTargetFps = if (previewFpsTarget.isFinite() && previewFpsTarget > 0f) {
                                    "${previewFpsTarget.roundToInt()}FPS"
                                } else "--FPS"
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp * designScale),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    listOf("1080P", miniTargetFps, miniOutputQuality).forEach { value ->
                                        Box(
                                            Modifier.weight(1f).clip(RoundedCornerShape(4.dp * designScale))
                                                .background(Brush.verticalGradient(listOf(Color(0xFF34383A), Color(0xFF121517))))
                                                .border(1.dp * designScale, Color(0xFF586367), RoundedCornerShape(4.dp * designScale))
                                                .padding(horizontal = 3.dp * designScale, vertical = 3.dp * designScale),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                value,
                                                color = if (value.endsWith("MP")) Color(0xFF5DE6D9) else Color(0xFFEAF2F1),
                                                fontSize = 8.sp * designScale,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                Text(
                                    "FPS  ${if (measuredPreviewFps.isFinite()) "%.1f".format(Locale.US, measuredPreviewFps) else "--"}",
                                    color = subForeground,
                                    fontSize = 10.sp * designScale,
                                    fontFamily = Fuji310Font
                                )
                                Text(
                                    if (batteryCharging) "PIN · ĐANG SẠC" else "PIN · ${batteryPercent.coerceAtLeast(0)}%",
                                    color = if (batteryWarningState.lowRed) Color(0xFFD8283C) else subForeground,
                                    fontSize = 10.sp * designScale,
                                    fontFamily = Fuji310Font
                                )
                                Spacer(Modifier.weight(1f))
                                Text(
                                    if (activeFilter == "None") "FILM · ẢNH GỐC" else "FILM · ${cameraLookDisplayName(context, activeFilter)}",
                                    color = if (activeFilter == "None") subForeground else Color(0xFFF0A030),
                                    fontFamily = Fuji310Font,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp * designScale,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().height(52.dp * designScale)
                    .clip(RoundedCornerShape(12.dp * designScale))
                    .background(if (lightUi) Color(0xFFEAEAEA) else Color(0xFF343638))
                    .border(1.dp * designScale, stroke, RoundedCornerShape(12.dp * designScale))
                    .padding(horizontal = 6.dp * designScale, vertical = 3.dp * designScale),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp * designScale)
            ) {
                Box(
                    Modifier.width(118.dp * designScale).fillMaxHeight()
                        .clip(RoundedCornerShape(9.dp * designScale))
                        .background(if (lightUi) Color(0xFFCCCCCC) else Color(0xFF55575A))
                        .clickable {
                            when {
                                livePhotoEnabled -> localizedToast(context, "Vui lòng tắt Live Photo", Toast.LENGTH_LONG).show()
                                nativeImageProcessingEnabled -> {
                                    nativeImageProcessingEnabled = false
                                    appPrefs.edit().putBoolean("native_image_processing_enabled", false).apply()
                                    showLunaNova = true
                                }
                                else -> showLunaNova = true
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "LUNA NOVA 1 · 60MP",
                        color = if (lightUi) Color(0xFF161616) else Color.White,
                        fontFamily = Fuji310Font,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp * designScale,
                        maxLines = 1
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "FOCUS  ${if (manualFocus > 0f) "%.1f".format(Locale.US, manualFocus) else "AUTO"}",
                            color = foreground,
                            fontSize = 10.sp * designScale,
                            fontFamily = Fuji310Font,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.weight(1f))
                        Text(if (focusLocked) "AF-L" else if (proAfMode == "MF") "MF" else "AF",
                            color = if (focusLocked) Color(0xFFF0A030) else foreground,
                            fontSize = 9.sp * designScale,
                            fontWeight = FontWeight.Bold)
                    }
                    if (maxFocus > 0f && availableAfModes?.contains(CameraCharacteristics.CONTROL_AF_MODE_OFF) == true) {
                        FujiEvRuler(
                            position = (manualFocus / maxFocus).coerceIn(0f, 1f),
                            minimum = 0,
                            maximum = 1000,
                            heightDp = 21.dp,
                            positionState = manualFocusDrawPositionState,
                            onPositionCommit = { commitManualFocusCommand() },
                            onPositionChange = { value -> queueManualFocusFraction(value / 1000f) }
                        )
                    } else {
                        Box(Modifier.fillMaxWidth().height(21.dp).clickable { camera?.let { applyAutoFocus(it) } })
                    }
                }
                Box(
                    Modifier.size(36.dp).clip(RoundedCornerShape(9.dp))
                        .background(if (aeLocked) Color(0xFFF0A030) else if (lightUi) Color(0xFFD0D0D0) else Color(0xFF55575A))
                        .clickable {
                            camera?.let { active ->
                                val next = !aeLocked
                                if (applyCameraAeLock(active, next)) {
                                    aeLocked = next
                                    CrashContextDiagnostics.recordUiEvent("AE_LOCK state=$next")
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) { Text("AE", color = Color(0xFF111111), fontWeight = FontWeight.Black, fontSize = 11.sp) }
                Box(
                    Modifier.size(36.dp).clip(RoundedCornerShape(9.dp))
                        .background(if (focusLocked) Color(0xFFF0A030) else if (lightUi) Color(0xFFD0D0D0) else Color(0xFF55575A))
                        .clickable {
                            camera?.let { active ->
                                val next = !focusLocked
                                if (applyCameraAfLock(active, next)) {
                                    focusLocked = next
                                    if (!next) runCatching { applyAutoFocus(active) }
                                    CrashContextDiagnostics.recordUiEvent("AF_LOCK state=$next")
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) { Text("AF", color = Color(0xFF111111), fontWeight = FontWeight.Black, fontSize = 11.sp) }
            }
            Row(
                Modifier.fillMaxWidth().weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp * designScale)
            ) {
                Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                    FujiShutterButton(
                        enabled = !isProcessing,
                        onLongPress = {
                            if (nightShotMode == "star_trails" && starTrailCaptureInProgress) takePhoto()
                            else startContinuousBurst()
                        },
                        onRelease = { stopContinuousBurst() },
                        onHalfPress = {
                            if (!focusLocked) {
                                invalidatePendingFocusLock(camera)
                                centerAfStatus = 0
                                manualAfOverrideUntilMs = SystemClock.elapsedRealtime() + 700L
                                if (manualFocus <= 0f && !milkyWayInfinityFocusEnabled) {
                                    camera?.let { active -> runCatching { applyAutoFocus(active) } }
                                }
                            }
                        },
                        onCapture = { takePhoto() },
                        modifier = Modifier.size(Tuning.CAMERA_SHUTTER_SIZE_DP.dp * designScale)
                    ) {
                        if (starTrailCaptureInProgress || bracketCaptureActive) {
                            FujiIconGlyph("close", Modifier.size(25.dp), Color.White)
                        } else if (shutterButtonBitmap != null) {
                            Image(shutterButtonBitmap!!, "Nút chụp", Modifier.fillMaxSize().clip(CircleShape), contentScale = ContentScale.Crop)
                        } else {
                            Text("CHỤP", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = Fuji310Font)
                        }
                        if (burstMode) {
                            Text("BURST · $burstFrameCount", color = Color.White, fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold, modifier = Modifier.align(Alignment.TopCenter)
                                    .offset(y = (-12).dp).clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xCC0B0D0E)).padding(horizontal = 5.dp, vertical = 2.dp))
                        }
                    }
                }
                Column(
                    Modifier.width(58.dp * designScale).fillMaxHeight(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    FujiCameraKey(
                        "T", Modifier.width(54.dp * designScale).height(57.dp * designScale),
                        secondary = "VÀO", scale = designScale,
                        onHold = { queueZoomHoldFrame(1, minZoom, maxZoom) },
                        onHoldEnd = { finishZoomHold() }
                    ) { animateZoomTo((zoomSel + 0.1f).coerceIn(minZoom, maxZoom)) }
                    Spacer(Modifier.height(7.dp * designScale))
                    FujiCameraKey(
                        "W", Modifier.width(54.dp * designScale).height(57.dp * designScale),
                        secondary = "RA", scale = designScale,
                        onHold = { queueZoomHoldFrame(-1, minZoom, maxZoom) },
                        onHoldEnd = { finishZoomHold() }
                    ) { animateZoomTo((zoomSel - 0.1f).coerceIn(minZoom, maxZoom)) }
                }
            }
        }
    }
    val leftHandedLayout = appPrefs.getBoolean("left_handed_layout_enabled", false)
    val simpleUiMode = appPrefs.getBoolean("simple_ui_mode_enabled", false)
    val leftPanelContent: @Composable (Modifier) -> Unit =
        if (leftHandedLayout) rightHardwareContent else leftHardwareContent
    val rightPanelContent: @Composable (Modifier) -> Unit =
        if (leftHandedLayout) leftHardwareContent else rightHardwareContent

    val previewPxPerDp = androidx.compose.ui.platform.LocalDensity.current.density
    val lcdPreviewLayer: @Composable (Modifier) -> Unit = { previewLayerModifier ->
        Box(
            previewLayerModifier.fillMaxWidth().background(Color.Black)
                .onSizeChanged {
                    Log.d("LUNA_LAYOUT", "LCD_SLOT ${it.width}px x ${it.height}px (${it.width / previewPxPerDp}dp x ${it.height / previewPxPerDp}dp)")
                }
        ) {
            // The preview frame and its AF reticle share one measured content rectangle.
            // The default 4:3 mode fills the entire inner bezel; alternate ratios are centered.
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val selectedPortraitHeightOverWidth = aspectRatios[
                    ratioIdx.coerceIn(0, aspectRatios.lastIndex)
                ].second
                val frameWidthOverHeight = if (isLandscape) {
                    selectedPortraitHeightOverWidth
                } else {
                    1f / selectedPortraitHeightOverWidth
                }
                val animatedFrameWidthOverHeight by animateFloatAsState(
                    targetValue = frameWidthOverHeight,
                    animationSpec = tween(Tuning.ASPECT_RATIO_ANIMATION_MS, easing = FastOutSlowInEasing),
                    label = "camera-preview-ratio"
                )
                val previewMaxWidth = maxWidth.coerceAtLeast(1.dp)
                val previewMaxHeight = maxHeight.coerceAtLeast(1.dp)
                val isDefaultFourThree = ratioIdx == 1
                val contentWidth = if (isDefaultFourThree) {
                    previewMaxWidth
                } else {
                    minOf(previewMaxWidth, previewMaxHeight * animatedFrameWidthOverHeight)
                }
                val contentHeight = if (isDefaultFourThree) {
                    previewMaxHeight
                } else {
                    contentWidth / animatedFrameWidthOverHeight
                }
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .width(contentWidth)
                        .height(contentHeight)
                        .clip(
                            RoundedCornerShape(
                                Tuning.CAMERA_PREVIEW_INNER_RADIUS_DP.dp * designScale
                            )
                        )
                ) {
                    previewContent(Modifier.fillMaxSize())
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                                    AnimatedVisibility(
                                        visible = !xPro3ModeEnabled && focusReticleVisible && !isProcessing,
                                        modifier = Modifier.offset(
                                            x = maxWidth * focusReticleX - 32.dp,
                                            y = maxHeight * focusReticleY - 32.dp
                                        ),
                                        enter = fadeIn(tween(120)) + scaleIn(
                                            animationSpec = spring(dampingRatio = 0.42f, stiffness = 480f),
                                            initialScale = 1.34f
                                        ),
                                        exit = fadeOut(tween(220)) + scaleOut(
                                            targetScale = 0.82f,
                                            animationSpec = tween(200, easing = FastOutSlowInEasing)
                                        )
                                    ) {
                                        Canvas(Modifier.size(64.dp)) {
                                            val stroke = 2.dp.toPx()
                                            val arm = 16.dp.toPx()
                                            val inset = 5.dp.toPx()
                                            val color = when {
                                                centerAfStatus < 0 -> Color(0xFFFF6262)
                                                centerAfStatus > 0 -> Color(0xFF70E69B)
                                                else -> Color(0xFFFFC85A)
                                            }
                                            val left = inset
                                            val top = inset
                                            val right = size.width - inset
                                            val bottom = size.height - inset
                                            drawLine(color, androidx.compose.ui.geometry.Offset(left, top), androidx.compose.ui.geometry.Offset(left + arm, top), stroke)
                                            drawLine(color, androidx.compose.ui.geometry.Offset(left, top), androidx.compose.ui.geometry.Offset(left, top + arm), stroke)
                                            drawLine(color, androidx.compose.ui.geometry.Offset(right - arm, top), androidx.compose.ui.geometry.Offset(right, top), stroke)
                                            drawLine(color, androidx.compose.ui.geometry.Offset(right, top), androidx.compose.ui.geometry.Offset(right, top + arm), stroke)
                                            drawLine(color, androidx.compose.ui.geometry.Offset(left, bottom - arm), androidx.compose.ui.geometry.Offset(left, bottom), stroke)
                                            drawLine(color, androidx.compose.ui.geometry.Offset(left, bottom), androidx.compose.ui.geometry.Offset(left + arm, bottom), stroke)
                                            drawLine(color, androidx.compose.ui.geometry.Offset(right - arm, bottom), androidx.compose.ui.geometry.Offset(right, bottom), stroke)
                                            drawLine(color, androidx.compose.ui.geometry.Offset(right, bottom - arm), androidx.compose.ui.geometry.Offset(right, bottom), stroke)
                                        }
                                    }
                                }
                }
            }
            if (!hasCam) {
                Text(
                    localizedUiText(context, "NO SIGNAL"),
                    color = Color(0xFFE8442B),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    }
    val lcdLogoFooter: @Composable (Modifier) -> Unit = { logoModifier ->
        Row(logoModifier.fillMaxWidth().height(27.dp * designScale), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val logoInk = if (lightUi) Color.Black else Color.White
            Box(Modifier.weight(1f).height(1.dp).background(logoInk.copy(alpha = 0.45f)))
            Image(
                painter = painterResource(R.drawable.fujifilm_logo_white),
                contentDescription = "FUJIFILM",
                modifier = Modifier.width(118.dp * designScale).height(22.dp * designScale),
                contentScale = ContentScale.Fit,
                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(logoInk)
            )
            Box(Modifier.weight(1f).height(1.dp).background(logoInk.copy(alpha = 0.45f)))
        }
    }

    FujiLeatherSurface(
        if (performanceMode) Modifier.fillMaxSize() else Modifier.fillMaxSize().animaTContent(),
        simpleMode = simpleUiMode,
        lightMode = lightUi
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val layoutMetrics = screenProfile.layoutFor(maxWidth.value, maxHeight.value)
            val topPlateHeight = layoutMetrics.topPlateHeight
            val leftColumnWidth = layoutMetrics.leftColumnWidth
            val rightColumnWidth = layoutMetrics.rightColumnWidth
            val chromeAlpha = if (hudVisible) ratioUiAlpha.value else 0f
            val pxPerDp = androidx.compose.ui.platform.LocalDensity.current.density

            var uiLeafEnabled by remember { mutableStateOf(appPrefs.getBoolean("battery_saver_enabled", false)) }
            var uiAfX by remember { mutableFloatStateOf(0.5f) }
            var uiAfY by remember { mutableFloatStateOf(0.5f) }
            val uiZoomState = camera?.cameraInfo?.zoomState?.value
            val uiMinZoom = uiZoomState?.minZoomRatio ?: 1f
            val uiMaxZoom = uiZoomState?.let { state ->
                maxTotalSelectableZoom(
                    Camera2Info.cameraReportedZoomMax(activeCameraDetails, state.maxZoomRatio),
                    Camera2Info.opticalZoomAssessment(activeCameraDetails, activePhysicalCameraDetails, camera2Inventory)
                )
            } ?: 2f
            fun queueUiZoomTarget(rawTarget: Float) {
                if (xHalfModeEnabled) {
                    val lockedZoom = XHalfModePolicy.lockedZoomRatio()
                    zoomSel = lockedZoom
                    zoomBarDrawRatio.floatValue = lockedZoom
                    actualZoomRatio = lockedZoom
                    digitalZoomCropScale = lockedZoom
                    runCatching { camera?.cameraControl?.setZoomRatio(lockedZoom) }
                    return
                }
                beginZoomBarInteraction()
                zoomInteractionGeneration[0]++
                val target = rawTarget.coerceIn(uiMinZoom, uiMaxZoom)
                // Drag and pinch share one conflated command stream; commit crop/prefs once
                // after the gesture settles instead of restarting a long animation per sample.
                zoomBarDrawRatio.floatValue = target
                zoomBarRequests.trySend(target to false)
                zoomSliderCommitJob[0]?.cancel()
                zoomSliderCommitJob[0] = scope.launch {
                    delay(130L)
                    zoomBarRequests.trySend(target to true)
                    finishZoomBarInteractionSoon()
                }
            }
            val continuousZoomActive = remember { booleanArrayOf(false) }
            val continuousZoomTargetLog = remember { floatArrayOf(ln(zoomBarDrawRatio.floatValue.coerceAtLeast(0.1f))) }
            val continuousZoomFilteredLog = remember { floatArrayOf(ln(zoomBarDrawRatio.floatValue.coerceAtLeast(0.1f))) }

            fun applyContinuousZoomDelta(delta: Float) {
                if (xHalfModeEnabled) {
                    val lockedZoom = XHalfModePolicy.lockedZoomRatio()
                    zoomSel = lockedZoom
                    zoomBarDrawRatio.floatValue = lockedZoom
                    actualZoomRatio = lockedZoom
                    digitalZoomCropScale = lockedZoom
                    runCatching { camera?.cameraControl?.setZoomRatio(lockedZoom) }
                    return
                }
                if (!delta.isFinite() || kotlin.math.abs(delta) < 0.00001f) return
                val activeCamera = camera
                val cameraZoomState = activeCamera?.cameraInfo?.zoomState?.value
                if (activeCamera == null || cameraZoomState == null) {
                    // A transiently unavailable ZoomState must never strand the graph-busy lease.
                    continuousZoomActive[0] = false
                    zoomHoldDirection[0] = 0
                    if (zoomBarInteractionActive) finishZoomBarInteractionSoon()
                    return
                }
                beginZoomBarInteraction()
                val minimum = uiMinZoom.coerceAtLeast(cameraZoomState.minZoomRatio)
                val maximum = uiMaxZoom.coerceAtLeast(minimum)
                val minimumLog = ln(minimum)
                val maximumLog = ln(maximum)
                zoomHoldDirection[0] = if (delta > 0f) 1 else -1
                if (!continuousZoomActive[0]) {
                                val current = zoomBarDrawRatio.floatValue.coerceIn(minimum, maximum)
                    continuousZoomTargetLog[0] = ln(current)
                    continuousZoomFilteredLog[0] = ln(current)
                    continuousZoomActive[0] = true
                }
                // UI delta = elapsed display time / 70 ms; one unit equals one legacy detent.
                continuousZoomTargetLog[0] = (continuousZoomTargetLog[0] + delta * (0.65f / 60f))
                    .coerceIn(minimumLog, maximumLog)
                val frameSeconds = (kotlin.math.abs(delta) * 0.07f).coerceIn(0.001f, 0.08f)
                val alpha = (1f - exp(-frameSeconds / 0.035f)).coerceIn(0f, 1f)
                continuousZoomFilteredLog[0] += (continuousZoomTargetLog[0] - continuousZoomFilteredLog[0]) * alpha
                val requestedRatio = exp(continuousZoomFilteredLog[0]).coerceIn(minimum, maximum)
                val plan = resolveZoomExecutionPlan(
                    requestedZoomRatio = requestedRatio,
                    minimumCameraRatio = cameraZoomState.minZoomRatio,
                    cameraReportedMaximum = Camera2Info.cameraReportedZoomMax(
                        activeCameraDetails, cameraZoomState.maxZoomRatio
                    ),
                    assessment = Camera2Info.opticalZoomAssessment(
                        activeCameraDetails, activePhysicalCameraDetails, camera2Inventory
                    )
                )
                // Keep the on-screen zoom/crop transform at display cadence. Only hardware
                // CameraX commands are coalesced by the 30Hz conflated queue.
                digitalZoomCropScale = plan.digitalCropRatio
                actualZoomRatio = plan.effectiveZoomRatio
                zoomBarDrawRatio.floatValue = plan.effectiveZoomRatio
                zoomBarRequests.trySend(plan.effectiveZoomRatio to false)
            }

            val uiEvMin = ((evRange?.lower ?: -9) * (evStep.takeIf { it > 0f } ?: (1f / 3f))).coerceAtMost(-1f)
            val uiEvMax = ((evRange?.upper ?: 9) * (evStep.takeIf { it > 0f } ?: (1f / 3f))).coerceAtLeast(1f)
            val uiNovaLabel = if (lunaNovaMode == "nova1") "NOVA 1 · 60MP" else null
            var remainingShotsEstimate by remember { mutableIntStateOf(-1) }
            LaunchedEffect(lunaNovaMode, nightShotMode, rawCaptureMode) {
                while (true) {
                    remainingShotsEstimate = withContext(Dispatchers.IO) {
                        CaptureStorageEstimate.availableShots(
                            context = context,
                            lunaNovaMode = lunaNovaMode,
                            nightShotMode = nightShotMode,
                            rawCaptureMode = rawCaptureMode
                        ) ?: -1
                    }
                    delay(15_000L)
                }
            }

            // X Half Film's remaining-shot counter should respond to the saved image at once,
            // then reconcile against real free storage after MediaStore finishes publishing it.
            var lastRemainingCountedUri by remember { mutableStateOf(lastUri) }
            LaunchedEffect(lastUri) {
                val newlySavedUri = lastUri ?: return@LaunchedEffect
                if (newlySavedUri == lastRemainingCountedUri) return@LaunchedEffect
                lastRemainingCountedUri = newlySavedUri
                if (remainingShotsEstimate >= 0) {
                    remainingShotsEstimate = (remainingShotsEstimate - 1).coerceAtLeast(0)
                }
                delay(1_200L)
                remainingShotsEstimate = withContext(Dispatchers.IO) {
                    CaptureStorageEstimate.availableShots(
                        context = context,
                        lunaNovaMode = lunaNovaMode,
                        nightShotMode = nightShotMode,
                        rawCaptureMode = rawCaptureMode
                    ) ?: remainingShotsEstimate
                }
            }
            val cameraStatusLines = listOf(
                "NHIỆT PIN: " + (measuredBatteryTempC.takeIf { it >= 0 }?.let { "$it°C" } ?: "--°C"),
                "GIỜ: $cameraClockText",
                "CÒN: " + (remainingShotsEstimate.takeIf { it >= 0 }?.let { "~$it ẢNH" } ?: "-- ẢNH")
            )
            val lastUiDragTickMs = remember { longArrayOf(0L) }
            fun playUiDragTick() {
                val now = SystemClock.elapsedRealtime()
                if (now - lastUiDragTickMs[0] >= 75L) {
                    lastUiDragTickMs[0] = now
                    FujiFeedback.dialClick(context)
                }
            }
            val cameraUiState = CameraUiState(
                ss = rememberUpdatedState(if (xHalfFilmModeEnabled) "AUTO" else cameraUiShutterText.value),
                activeFilterId = activeFilter,
                filterExpanded = filterDialogVisible,
                filterRows = camera310FilterPresets,
                filterCount = camera310FilterPresets.size,
                lightUi = lightUi,
                torchEnabled = torchEnabled,
                flashPulseEnabled = flashPulseEnabled,
                shutter01 = cameraUiShutterFraction,
                iso01 = cameraUiIsoFraction,
                albumThumbnail = latestAlbumThumbnail,
                isProcessing = isProcessing,
                kelvin01 = ((manualColorTemp - 2000) / 8000f).coerceIn(0f, 1f),
                novaSummary = if (lunaNovaMode == "off") "Original" else "Luna Nova 1 · 60MP",
                cameraSummary = cameraStatusLines,
                fNumber = (apertureValue.takeIf { it > 0f } ?: activeCameraDetails?.apertures?.minOrNull())
                    ?.let { "F%.1f".format(Locale.US, it) } ?: "F--",
                iso = rememberUpdatedState(if (xHalfFilmModeEnabled) "AUTO" else cameraUiIsoText.value),
                kelvin = if (xHalfFilmModeEnabled || !manualColorTempEnabled) "AUTO" else "${manualColorTemp}K",
                ev = evDragPositionState.floatValue * (evStep.takeIf { it > 0f } ?: (1f / 3f)),
                evMin = uiEvMin,
                evMax = uiEvMax,
                batteryPct = batteryPercent,
                batteryLook = when {
                    batteryCharging -> BatteryLook.CHARGING
                    batteryPercent <= 5 -> BatteryLook.CRITICAL
                    batteryPercent <= 20 -> BatteryLook.LOW
                    batterySaverEnabled || uiLeafEnabled -> BatteryLook.SAVER
                    else -> BatteryLook.NORMAL
                },
                batteryText = if (batteryCharging) "CHARGING" else "GOOD",
                tempC = measuredBatteryTempC.coerceAtLeast(0),
                timerSeconds = timerSec,
                timerMenuVisible = false,
                countdown = countdown,
                levelVisible = levelEnabled,
                horizonRollDegrees = horizonRollDegreesState,
                batteryLow = batteryWarningState.blinking,
                batteryBlinkOn = batteryLowBlinkOn,
                aspect = "4:3",
                dr = "DR100",
                focus01 = manualFocusDrawPositionState.floatValue.coerceIn(0f, 1f),
                focusText = if (manualFocusDragActive) {
                    String.format(Locale.US, "%.1f", pendingManualFocusValue[0])
                } else if (manualFocus <= 0f) "AUTO" else String.format(Locale.US, "%.1f", manualFocus),
                zoom01 = ((zoomBarDrawRatio.floatValue - uiMinZoom) / (uiMaxZoom - uiMinZoom).coerceAtLeast(0.001f)).coerceIn(0f, 1f),
                zoomText = String.format(Locale.US, "%.1fx", zoomBarDrawRatio.floatValue),
                aeLocked = aeLocked,
                afLocked = focusLocked,
                hideOsd = previewHudHidden,
                fullscreenPreview = false,
                nightShotEnabled = nightShotMode == "night",
                nightShotDurationSeconds = nightShotDurationSeconds,
                filterOn = filterDialogVisible || activeFilter != "None",
                selectedInterface = selectedCameraInterface,
                interfaceMenuExpanded = showInterfaceMenu,
                novaLabel = uiNovaLabel,
                busy = isProcessing,
                leafOn = uiLeafEnabled,
                afX = if (focusReticleVisible && !xPro3ModeEnabled) uiAfX else -2f,
                afY = if (focusReticleVisible && !xPro3ModeEnabled) uiAfY else -2f,
                afState = when {
                    focusLocked -> AfState.LOCKED
                    centerAfStatus < 0 -> AfState.FAILED
                    centerAfStatus > 0 -> AfState.FOCUSING
                    else -> AfState.IDLE
                }
            )
            fun requestInterfaceSelection(target: CameraInterfaceMode) {
                when {
                    captureSubmissionInFlight || capturePipelineInFlight || multiFrameHoldActive ||
                        isProcessing || burstMode || bracketCaptureActive ||
                        zoomBarInteractionActive || zoomAnimationActive ||
                        livePhotoCaptureInProgress || nightShotCaptureInProgress || starTrailCaptureInProgress -> {
                        showInterfaceMenu = false
                        localizedToast(
                            context,
                            "Không thể đổi giao diện khi camera đang chụp, zoom hoặc xử lý ảnh.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    target == selectedCameraInterface -> showInterfaceMenu = false
                    else -> {
                        showInterfaceMenu = false
                        showQuick = false
                        filterDialogVisible = false
                        nightShotTonePadVisible = false
                        interfaceTransitionTarget = target
                    }
                }
            }
            val cameraUiActions = CameraUiActions(
                onInterfaceToggle = { showInterfaceMenu = !showInterfaceMenu },
                onInterfaceSelect = { requestInterfaceSelection(it) },
                onMenu = { showQuick = !showQuick },
                onTheme = {
                    lightUi = !lightUi
                    appPrefs.edit().putBoolean("camera_light_ui_enabled", lightUi).apply()
                    CrashContextDiagnostics.recordUiEvent("CAMERA_THEME light=$lightUi")
                },
                onFlash = {
                    val nextMode = when (illuminationMode) {
                        "off" -> "pulse"
                        "pulse" -> "continuous"
                        else -> "off"
                    }
                    illuminationMode = nextMode
                    appPrefs.edit()
                        .putString("camera_illumination_mode", nextMode)
                        .putInt(
                            "camera_flash_mode",
                            if (nextMode == "continuous") ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF
                        )
                        .apply()
                    CrashContextDiagnostics.recordUiEvent("CAMERA_ILLUMINATION mode=$nextMode")
                },
                onFilterSelect = { selected ->
                    val nextFilter = if (
                        selected != "None" && activeFilter.equals(selected, ignoreCase = true)
                    ) "None" else selected
                    FujiFeedback.keyTick(context)
                    activeFilter = nextFilter
                    appPrefs.edit().putString("selected_filter", nextFilter).apply()
                    filterDialogVisible = false
                    CrashContextDiagnostics.recordUiEvent("PREVIEW_FILTER_REQUESTED id=$nextFilter")
                },
                onShutterFraction = { fraction -> if (manualSensorAdjustmentsAllowed) queueManualShutterFraction(fraction) },
                onIsoFraction = { fraction -> if (manualSensorAdjustmentsAllowed) queueManualIsoFraction(fraction) },
                onShutterAuto = {
                    pendingManualIsoValue[0] = manualIso
                    pendingManualIsoEnabled[0] = manualIsoEnabled
                    pendingManualShutterValue[0] = manualShutterNs
                    pendingManualShutterEnabled[0] = false
                    manualSensorDragActive = true
                    commitManualSensorCommand()
                },
                onIsoAuto = {
                    pendingManualIsoValue[0] = manualIso
                    pendingManualIsoEnabled[0] = false
                    pendingManualShutterValue[0] = manualShutterNs
                    pendingManualShutterEnabled[0] = manualShutterEnabled
                    manualSensorDragActive = true
                    commitManualSensorCommand()
                },
                onKelvinAuto = {
                    manualColorTempEnabled = false
                    appPrefs.edit().putBoolean("pro_manual_wb_enabled", false).apply()
                    camera?.let { active -> runCatching { applyAutoWhiteBalance(active) } }
                },
                onTimerMenu = {
                    timerSec = when (timerSec) {
                        0 -> 3
                        3 -> 5
                        5 -> 10
                        else -> 0
                    }
                    appPrefs.edit().putInt("camera_timer_seconds", timerSec).apply()
                    timerMenuVisible = false
                },
                onFullscreenPreview = {
                    previewHudHidden = !previewHudHidden
                    if (previewHudHidden) showQuick = false
                },
                onCycleNightShot = {
                    if (isProcessing || nightShotCaptureInProgress || starTrailCaptureInProgress) {
                        modeActivationMessage = "ĐANG XỬ LÝ ẢNH · VUI LÒNG CHỜ"
                    } else {
                        val nextDuration = when {
                            nightShotMode != "night" -> 3
                            nightShotDurationSeconds == 3 -> 5
                            nightShotDurationSeconds == 5 -> 10
                            else -> 0
                        }
                        val pausedLunaNova = nextDuration > 0 && lunaNovaMode != "off"
                        if (pausedLunaNova) {
                            lunaNovaMode = "off"
                            appPrefs.edit().putString("lunanova_mode", "off").apply()
                        }
                        nightShotMode = if (nextDuration == 0) "off" else "night"
                        if (nextDuration > 0) nightShotDurationSeconds = nextDuration
                        appPrefs.edit()
                            .putString("nightshot_mode", nightShotMode)
                            .putInt("nightshot_duration_seconds", nightShotDurationSeconds)
                            .apply()
                        showLunaNova = false
                        showQuick = false
                        modeActivationMessage = when {
                            pausedLunaNova -> "LUNANOVA TẠM DỪNG\nNIGHT SHOT ĐÃ ĐƯỢC KÍCH HOẠT"
                            nextDuration == 0 -> "NIGHT SHOT ĐÃ TẮT"
                            else -> "NIGHT SHOT · ${nextDuration}s\nSẴN SÀNG CHỤP"
                        }
                    }
                },
                onTimerSelect = { seconds ->
                    timerSec = seconds.coerceIn(0, 10)
                    appPrefs.edit().putInt("camera_timer_seconds", timerSec).apply()
                    timerMenuVisible = false
                },
                onKelvinFraction = { fraction ->
                    if (manualSensorAdjustmentsAllowed) {
                        manualColorTemp = (2000 + (fraction.coerceIn(0f, 1f) * 8000f).roundToInt()).coerceIn(2000, 10000)
                        manualColorTempEnabled = true
                        camera?.let { active -> runCatching { applyManualWhiteBalance(active, manualColorTemp) } }
                    }
                },
                onSensorFinished = { commitManualSensorCommand() },
                onZoomFinished = {
                    zoomHoldDirection[0] = 0
                    zoomHoldTimingNanos[0] = 0L
                    zoomHoldTimingNanos[1] = 0L
                    zoomSliderCommitJob[0]?.cancel()
                    if (continuousZoomActive[0]) {
                        val committedRatio = exp(continuousZoomFilteredLog[0]).coerceIn(uiMinZoom, uiMaxZoom)
                        continuousZoomActive[0] = false
                        continuousZoomTargetLog[0] = ln(committedRatio)
                        continuousZoomFilteredLog[0] = ln(committedRatio)
                        zoomBarRequests.trySend(committedRatio to true)
                    } else {
                        zoomBarRequests.trySend(zoomBarDrawRatio.floatValue to true)
                    }
                    if (zoomBarInteractionActive) finishZoomBarInteractionSoon()
                },
                onZoomDelta = { delta -> applyContinuousZoomDelta(delta) },
                onZoomStepTap = { direction ->
                    queueUiZoomTarget(
                        (zoomBarDrawRatio.floatValue * exp(direction * 0.65f / 60f))
                            .coerceIn(uiMinZoom, uiMaxZoom)
                    )
                },
                onZoomStep = { direction ->
                    queueUiZoomTarget(zoomBarDrawRatio.floatValue * exp(direction * 0.65f / 60f))
                },
                onLeaf = {
                    uiLeafEnabled = !uiLeafEnabled
                    appPrefs.edit().putBoolean("battery_saver_enabled", uiLeafEnabled).apply()
                },
                onAeL = {
                    camera?.let { active ->
                        val next = !aeLocked
                        if (applyCameraAeLock(active, next)) aeLocked = next
                    }
                },
                onAfL = { afX, afY ->
                    uiAfX = afX.coerceIn(0f, 1f)
                    uiAfY = afY.coerceIn(0f, 1f)
                    showFocusReticle(uiAfX, uiAfY)
                    camera?.let { active ->
                        if (focusLocked) {
                            invalidatePendingFocusLock(active)
                            runCatching { active.cameraControl.cancelFocusAndMetering() }
                            runCatching { applyAutoFocus(active) }
                            centerAfStatus = 0
                        } else {
                            val width = previewView.width
                            val height = previewView.height
                            if (width <= 0 || height <= 0) {
                                centerAfStatus = -1
                                android.util.Log.w("FUJI_AF", "AF-L rejected: preview has no dimensions")
                            } else {
                                invalidatePendingFocusLock(active)
                                val requestId = focusLockRequestGeneration
                                val point = previewView.meteringPointFactory.createPoint(
                                    (afX.coerceIn(0f, 1f) * width).coerceIn(0f, width.toFloat()),
                                    (afY.coerceIn(0f, 1f) * height).coerceIn(0f, height.toFloat())
                                )
                                val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF)
                                    .disableAutoCancel().build()
                                val future = runCatching { active.cameraControl.startFocusAndMetering(action) }
                                    .onFailure { android.util.Log.e("FUJI_AF", "AF-L request failed", it) }
                                    .getOrNull()
                                if (future == null) {
                                    focusLocked = false
                                    aeLocked = false
                                    centerAfStatus = -1
                                } else {
                                    centerAfStatus = 0
                                    future.addListener({
                                        if (camera !== active || focusLockRequestGeneration != requestId) return@addListener
                                        val focusSucceeded = runCatching {
                                            future.get().isFocusSuccessful
                                        }.getOrDefault(false)
                                        // A successful FocusMeteringAction alone can still leave
                                        // CONTINUOUS_PICTURE active on some Camera2 HALs. Switch
                                        // to a one-shot AUTO trigger after focus succeeds, then
                                        // return to continuous AF only when the user toggles AF-L off.
                                        val camera2LockApplied = focusSucceeded &&
                                            runCatching { applyCameraAfLock(active, locked = true) }
                                                .getOrDefault(false)
                                        focusLocked = camera2LockApplied
                                        aeLocked = false
                                        centerAfStatus = if (camera2LockApplied) 1 else -1
                                        if (focusSucceeded && !camera2LockApplied) {
                                            localizedToast(
                                                context,
                                                "Camera không hỗ trợ khóa nét AF-L thật ở chế độ này.",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                        android.util.Log.i(
                                            "FUJI_AF",
                                            "AF_L_ONLY focusSucceeded=$focusSucceeded camera2LockApplied=$camera2LockApplied point=$afX,$afY"
                                        )
                                    }, mainExecutor)
                                }
                            }
                        }
                    }
                },
                onFocusAuto = {
                    // AUTO keeps controlling autofocus; only the ruler is repurposed as simulated aperture.
                    resetManualFocusToAuto()
                },
                onFocusChange = { fraction ->
                    playUiDragTick()
                    queueManualFocusFraction(fraction)
                },
                onEvChange = { value ->
                    playUiDragTick()
                    val step = evStep.takeIf { it > 0f } ?: (1f / 3f)
                    val visualIndex = (value / step).coerceIn(
                        (uiEvMin / step), (uiEvMax / step)
                    )
                    // Keep the pointer/fill continuously aligned with the HTML range track.
                    // Camera2 still receives its supported discrete exposure-compensation step.
                    queueEvCommand(visualIndex.roundToInt(), visualIndex)
                },
                onZoomFraction = { fraction ->
                    queueUiZoomTarget(uiMinZoom + fraction * (uiMaxZoom - uiMinZoom))
                },
                onPinch = { /* Pinch-to-zoom is disabled; use W/T or the zoom bar. */ },
                onTapFocus = { x, y ->
                    uiAfX = x.coerceIn(0f, 1f)
                    uiAfY = y.coerceIn(0f, 1f)
                    showFocusReticle(uiAfX, uiAfY)
                    camera?.let { active ->
                        val px = (previewView.width * x).coerceIn(0f, previewView.width.toFloat())
                        val py = (previewView.height * y).coerceIn(0f, previewView.height.toFloat())
                        val point = previewView.meteringPointFactory.createPoint(px, py)
                        val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF)
                            .disableAutoCancel().build()
                        runCatching { active.cameraControl.startFocusAndMetering(action) }
                        centerAfStatus = 0
                    }
                },
                onAlbum = { openLatestPhotoInNativeGallery() },
                onFilter = {
                    nightShotTonePadVisible = false
                    activeFilter = appPrefs.getString("selected_filter", activeFilter) ?: activeFilter
                    filterDialogVisible = !filterDialogVisible
                    CrashContextDiagnostics.recordUiEvent("FILM_FILTER_PANEL_TOGGLE visible=${filterDialogVisible}")
                },
                onNova = {
                    when {
                        livePhotoEnabled -> localizedToast(
                            context,
                            "Vui lòng tắt Live Photo trước khi mở LunaNova.",
                            Toast.LENGTH_LONG
                        ).show()
                        else -> {
                            if (nativeImageProcessingEnabled) {
                                nativeImageProcessingEnabled = false
                                appPrefs.edit().putBoolean("native_image_processing_enabled", false).apply()
                            }
                            showLunaNova = true
                        }
                    }
                },
                onXPro3Mode = { showInterfaceMenu = true },
                onHalfMode = { showInterfaceMenu = true },
                onSetting = onOpenSettings,
                onShutter = { takePhoto() },
                onHoldStart = { startContinuousBurst() },
                onHoldEnd = { stopContinuousBurst() }
            )
            LaunchedEffect(
                cameraGraphRecoveryRetryPending,
                cameraGraphRecoveryRetrySignature,
                cameraGraphRecoveryStartGeneration,
                captureSetupReady,
                captureSubmissionInFlight,
                capturePipelineInFlight,
                isProcessing,
                nightShotCaptureInProgress,
                starTrailCaptureInProgress,
                multiFrameHoldActive,
                bracketCaptureActive,
                cameraBindGeneration,
                cameraScreenVisible,
                camera,
                imageCapture,
                mode,
                lunaNovaMode,
                nightShotMode,
                rawCaptureMode
            ) {
                if (!cameraGraphRecoveryRetryPending) return@LaunchedEffect
                val currentSignature = "$mode|$lunaNovaMode|$nightShotMode|$rawCaptureMode"
                if (!cameraScreenVisible || currentSignature != cameraGraphRecoveryRetrySignature) {
                    cameraGraphRecoveryRetryPending = false
                    return@LaunchedEffect
                }
                if (!captureSetupReady ||
                    cameraBindGeneration <= cameraGraphRecoveryStartGeneration ||
                    captureSubmissionInFlight ||
                    capturePipelineInFlight ||
                    isProcessing ||
                    nightShotCaptureInProgress ||
                    starTrailCaptureInProgress ||
                    multiFrameHoldActive ||
                    bracketCaptureActive ||
                    camera == null ||
                    imageCapture == null
                ) return@LaunchedEffect

                // Let the replacement CameraGraph produce at least one stable preview frame.
                val readyGeneration = cameraBindGeneration
                delay(450L)
                if (!cameraGraphRecoveryRetryPending ||
                    !cameraScreenVisible ||
                    cameraGraphRecoveryRetrySignature != "$mode|$lunaNovaMode|$nightShotMode|$rawCaptureMode" ||
                    !captureSetupReady ||
                    cameraBindGeneration != readyGeneration ||
                    captureSubmissionInFlight ||
                    capturePipelineInFlight ||
                    isProcessing ||
                    nightShotCaptureInProgress ||
                    starTrailCaptureInProgress ||
                    multiFrameHoldActive ||
                    bracketCaptureActive ||
                    camera == null ||
                    imageCapture == null
                ) return@LaunchedEffect

                cameraGraphRecoveryRetryPending = false
                cameraGraphRecoveryRetryDispatching = true
                localizedToast(
                    context,
                    "Camera đã khôi phục. Đang thử lại một lần với cùng chế độ chụp.",
                    Toast.LENGTH_SHORT
                ).show()
                try {
                    cameraUiActions.onShutter()
                } finally {
                    cameraGraphRecoveryRetryDispatching = false
                }
            }
            // Load the real bundled leather material. The old lookup searched for
            // "bg_leather", while the drawable in this project is
            // drawable-nodpi/fuji_leather_texture.webp, so it was never selected.
            val bgLeatherPainter = rememberFujiLeatherPainter()
            LaunchedEffect(interfaceTransitionTarget) {
                val target = interfaceTransitionTarget ?: return@LaunchedEffect
                val previousInterface = selectedCameraInterface
                interfaceTransitionMessage = when (target) {
                    CameraInterfaceMode.X_PRO_3 -> "FUJIFILM X-PRO 3"
                    CameraInterfaceMode.X_HALF -> "FUJIFILM X HALF"
                    CameraInterfaceMode.X_HALF_FILM -> "FUJIFILM X HALF FILM"
                    CameraInterfaceMode.STANDARD -> "STANDARD CAMERA"
                }
                interfaceTransitionTextVisible = false
                interfaceTransitionIrisVisible = true
                // Open the radial lens, install the selected layout while the display is
                // covered, briefly show its title, then retract the iris to reveal it.
                delay(if (performanceMode) 150L else 305L)
                selectedCameraInterface = target
                interfaceTransitionTextVisible = true
                delay(if (performanceMode) 65L else 120L)
                interfaceTransitionTextVisible = false
                interfaceTransitionIrisVisible = false

                if (xHalfModeEnabled) {
                    val lockedZoom = XHalfModePolicy.lockedZoomRatio()
                    zoomSel = lockedZoom
                    zoomPreferredCameraId = null
                    zoomBarDrawRatio.floatValue = lockedZoom
                    actualZoomRatio = lockedZoom
                    digitalZoomCropScale = lockedZoom
                    zoomRestorePending = false
                    runCatching { camera?.cameraControl?.setZoomRatio(lockedZoom) }
                    runCatching { digitalZoomPreviewEffect.updateCropScale(previewView, lockedZoom) }
                    lunaNovaMode = LunaNovaCapturePolicy.MODE_OFF
                    nightShotMode = "off"
                    nightShotTonePadVisible = false
                    showLunaNova = false
                    appPrefs.edit()
                        .putFloat("camera_zoom_ratio", lockedZoom)
                        .putString("lunanova_mode", LunaNovaCapturePolicy.MODE_OFF)
                        .putString("nightshot_mode", "off")
                        .apply()
                }

                showLunaNova = false
                // Keep a valid look when moving between camera interfaces. The mode-specific
                // catalog effects below reset only looks that the destination cannot display.
                if (target == CameraInterfaceMode.X_HALF_FILM) {
                    // Film mode is auto-only; don't erase X Half's saved manual exposure/WB.
                    camera?.let { active ->
                        runCatching {
                            applyCameraExposureState(active, false, false, manualIso, manualShutterNs, manualIso, manualShutterNs)
                        }.onFailure {
                            android.util.Log.w("FUJI_XHALF_FILM", "Could not set AE auto", it)
                        }
                        runCatching { applyAutoWhiteBalance(active) }
                    }
                } else if (previousInterface == CameraInterfaceMode.X_HALF_FILM) {
                    // Restore the independent X Half manual profile when leaving Film mode.
                    camera?.let { active ->
                        runCatching {
                            applyCameraExposureState(
                                active, manualIsoEnabled, manualShutterEnabled,
                                manualIso, manualShutterNs, manualIso, manualShutterNs
                            )
                        }.onFailure {
                            android.util.Log.w("FUJI_XHALF_FILM", "Could not restore manual exposure", it)
                        }
                        runCatching {
                            if (manualColorTempEnabled) applyManualWhiteBalance(active, manualColorTemp)
                            else applyAutoWhiteBalance(active)
                        }
                    }
                }

                delay(if (performanceMode) 170L else 355L)
                interfaceTransitionMessage = ""
                interfaceTransitionTarget = null
            }
            if (xPro3ModeEnabled) {
                XPro3ModeUi(
                    modifier = Modifier.fillMaxSize(),
                    leather = bgLeatherPainter,
                    logo = painterResource(R.drawable.fujifilm_logo_white),
                    albumThumbnail = latestAlbumThumbnail,
                    preview = { lcdPreviewLayer(Modifier.fillMaxSize()) },
                    shutterText = cameraUiShutterText.value,
                    apertureText = cameraUiState.fNumber.removePrefix("F").removePrefix("f").trim(),
                    isoText = cameraUiIsoText.value,
                    kelvinText = if (manualColorTempEnabled) "${manualColorTemp}K" else "AUTO",
                    evValue = evDragPositionState.floatValue * (evStep.takeIf { it > 0f } ?: (1f / 3f)),
                    evMinimum = uiEvMin,
                    evMaximum = uiEvMax,
                    focusFraction = manualFocusDrawPositionState.floatValue.coerceIn(0f, 1f),
                    focusText = if (manualFocusDragActive) String.format(Locale.US, "%.1f", pendingManualFocusValue[0]) else if (manualFocus <= 0f) "AUTO" else String.format(Locale.US, "%.1f", manualFocus),
                    zoomText = String.format(Locale.US, "%.1fx", zoomBarDrawRatio.floatValue),
                    horizonRollDegrees = horizonRollDegreesState,
                    batteryPercent = batteryPercent,
                    statsLines = cameraUiState.cameraSummary,
                    novaMode = when {
                        rawCaptureMode == "raw" -> "raw"
                        lunaNovaMode == "nova1" -> "nova1"
                        else -> "off"
                    },
                    focusReticleX = focusReticleX,
                    focusReticleY = focusReticleY,
                    focusReticleVisible = focusReticleVisible && !isProcessing,
                    focusStatus = centerAfStatus,
                    activeFilter = activeFilter,
                    filterItems = xPro3FilterPresets,
                    selectedInterface = selectedCameraInterface,
                    interfaceMenuExpanded = showInterfaceMenu,
                    onInterfaceToggle = { cameraUiActions.onInterfaceToggle() },
                    onInterfaceSelect = { cameraUiActions.onInterfaceSelect(it) },
                    onFlash = { cameraUiActions.onFlash() },
                    flashText = when (illuminationMode) {
                        "off" -> "FLASH OFF"
                        "pulse" -> "FLASH AUTO"
                        else -> "LED ON"
                    },
                    onTimer = { cameraUiActions.onTimerMenu() },
                    nightShotActive = nightShotMode != "off",
                    onNightShot = { cameraUiActions.onCycleNightShot() },
                    onGallery = { cameraUiActions.onAlbum() },
                    onSettings = { cameraUiActions.onSetting() },
                    onReturnToStandard = {
                        if (interfaceTransitionTarget == null) interfaceTransitionTarget = CameraInterfaceMode.STANDARD
                    },
                    onShutter = { cameraUiActions.onShutter() },
                    onShutterHoldStart = { cameraUiActions.onHoldStart() },
                    onShutterHoldEnd = { cameraUiActions.onHoldEnd() },
                    onEvChange = { cameraUiActions.onEvChange(it) },
                    onEvFinished = { commitEvCommand() },
                    onFocusChange = { cameraUiActions.onFocusChange(it) },
                    onFocusFinished = { commitManualFocusCommand() },
                    onTapFocus = { x, y -> cameraUiActions.onTapFocus(x, y) },
                    onPinch = { scaleDelta ->
                        val current = zoomBarDrawRatio.floatValue
                        if (scaleDelta.isFinite() && scaleDelta > 0f) {
                            queueUiZoomTarget(current * scaleDelta)
                        }
                    },
                    onNovaModeSelect = { selected ->
                        when (selected) {
                            "off" -> {
                                lunaNovaMode = LunaNovaCapturePolicy.MODE_OFF
                                rawCaptureMode = "jpeg"
                                appPrefs.edit()
                                    .putString("lunanova_mode", "off")
                                    .putString("raw_capture_mode", "jpeg")
                                    .apply()
                                modeActivationMessage = null
                            }
                            "nova1" -> {
                                when {
                                    mode !in setOf("Photo", "Pro") ->
                                        localizedToast(context, "Luna Nova 1 cần chế độ Photo hoặc Pro.", Toast.LENGTH_LONG).show()
                                    nightShotMode != "off" ->
                                        localizedToast(context, "Hãy tắt Night Shot trước khi chọn Luna Nova 1.", Toast.LENGTH_LONG).show()
                                    else -> {
                                        if (livePhotoEnabled) {
                                            livePhotoEnabled = false
                                            appPrefs.edit().putBoolean("live_photo_enabled", false).apply()
                                        }
                                        if (nativeImageProcessingEnabled) {
                                            nativeImageProcessingEnabled = false
                                            appPrefs.edit().putBoolean("native_image_processing_enabled", false).apply()
                                        }
                                        lunaNovaMode = LunaNovaCapturePolicy.MODE_NOVA_1
                                        rawCaptureMode = "jpeg"
                                        appPrefs.edit()
                                            .putString("lunanova_mode", "nova1")
                                            .putString("raw_capture_mode", "jpeg")
                                            .apply()
                                        modeActivationMessage = "LUNA NOVA 1 · 60MP ĐÃ KÍCH HOẠT"
                                    }
                                }
                            }
                            "raw" -> {
                                val activeCamera = camera
                                val rawSupported = activeCamera?.let { active ->
                                    runCatching {
                                        ImageCapture.getImageCaptureCapabilities(active.cameraInfo)
                                            .supportedOutputFormats.contains(ImageCapture.OUTPUT_FORMAT_RAW)
                                    }.getOrDefault(false)
                                } ?: false
                                when {
                                    mode != "Pro" ->
                                        localizedToast(context, "RAW cần chế độ Pro trên camera này.", Toast.LENGTH_LONG).show()
                                    !rawSupported ->
                                        localizedToast(context, "Thiết bị/camera hiện tại không hỗ trợ RAW.", Toast.LENGTH_LONG).show()
                                    nativeImageProcessingEnabled || livePhotoEnabled || nightShotMode != "off" ||
                                        uhdCaptureEnabled || fhdCaptureEnabled || uhdPlusCaptureEnabled ||
                                        burstMode || hdrBracketMode || focusBracketMode ->
                                        localizedToast(context, "RAW không kết hợp với xử lý ảnh, Live Photo, Night Shot, Burst hoặc Bracketing.", Toast.LENGTH_LONG).show()
                                    else -> {
                                        lunaNovaMode = LunaNovaCapturePolicy.MODE_OFF
                                        rawCaptureMode = "raw"
                                        appPrefs.edit()
                                            .putString("lunanova_mode", "off")
                                            .putString("raw_capture_mode", "raw")
                                            .apply()
                                        modeActivationMessage = "RAW ĐÃ ĐƯỢC CHỌN"
                                    }
                                }
                            }
                        }
                    },
                    onZoomFrame = { direction -> queueZoomHoldFrame(direction, uiMinZoom, uiMaxZoom) },
                    onZoomFinished = { finishZoomHold() },
                    onFilterSelect = { selected -> cameraUiActions.onFilterSelect(selected) }
                )
            } else if (xHalfModeEnabled) {
                XHalfModeUi(
                    modifier = Modifier.fillMaxSize(),
                    leather = bgLeatherPainter,
                    filmMode = xHalfFilmModeEnabled,
                    // The app/HUD stays landscape. The live viewfinder is fixed portrait 3:4;
                    // physical grip changes only the still image crop and output orientation.
                    previewLandscape = false,
                    selectedInterface = selectedCameraInterface,
                    interfaceMenuExpanded = showInterfaceMenu,
                    onInterfaceToggle = { cameraUiActions.onInterfaceToggle() },
                    onInterfaceSelect = { cameraUiActions.onInterfaceSelect(it) },
                    albumThumbnail = latestAlbumThumbnail,
                    preview = { lcdPreviewLayer(Modifier.fillMaxSize()) },
                    shutterText = cameraUiShutterText.value,
                    isoText = cameraUiIsoText.value,
                    kelvinText = if (manualColorTempEnabled) "${manualColorTemp}K" else "AUTO",
                    shutterFraction = cameraUiShutterFraction.floatValue,
                    isoFraction = cameraUiIsoFraction.floatValue,
                    kelvinFraction = ((manualColorTemp - 2000) / 8000f).coerceIn(0f, 1f),
                    shutterAuto = !manualShutterEnabled,
                    isoAuto = !manualIsoEnabled,
                    kelvinAuto = !manualColorTempEnabled,
                    evValue = evDragPositionState.floatValue * (evStep.takeIf { it > 0f } ?: (1f / 3f)),
                    evMinimum = uiEvMin,
                    evMaximum = uiEvMax,
                    focusFraction = manualFocusDrawPositionState.floatValue,
                    focusAuto = proAfMode != "MF",
                    batteryPercent = batteryPercent,
                    remainingShots = remainingShotsEstimate,
                    statsLines = cameraUiState.cameraSummary,
                    flashText = when (illuminationMode) {
                        "off" -> "FLASH OFF"
                        "pulse" -> "FLASH AUTO"
                        else -> "LED ON"
                    },
                    onFlash = { cameraUiActions.onFlash() },
                    capturedFrameUri = lastUri?.toString(),
                    fNumber = cameraUiState.fNumber.removePrefix("F").removePrefix("f").trim(),
                    actualIso = if (manualIsoEnabled) manualIso else latestCamera2Iso.get(),
                    maximumFocusDiopters = maxFocus,
                    manualFocusMode = proAfMode == "MF",
                    focusStatus = centerAfStatus,
                    timerSeconds = timerSec,
                    activeFilter = activeFilter,
                    filterItems = xHalfFilterPresets,
                    onTimer = {
                        timerSec = XHalfModePolicy.nextFilmTimerSeconds(timerSec)
                        appPrefs.edit().putInt("camera_timer_seconds", timerSec).apply()
                        timerMenuVisible = false
                    },
                    onGallery = { cameraUiActions.onAlbum() },
                    onSettings = { cameraUiActions.onSetting() },
                    onReturnToStandard = {
                        if (interfaceTransitionTarget == null) interfaceTransitionTarget = CameraInterfaceMode.STANDARD
                    },
                    onShutter = { cameraUiActions.onShutter() },
                    onFilterSelect = { cameraUiActions.onFilterSelect(it) },
                    onTapFocus = { x, y -> cameraUiActions.onTapFocus(x, y) },
                    onShutterFraction = { cameraUiActions.onShutterFraction(it) },
                    onIsoFraction = { cameraUiActions.onIsoFraction(it) },
                    onKelvinFraction = { cameraUiActions.onKelvinFraction(it) },
                    onShutterAuto = { cameraUiActions.onShutterAuto() },
                    onIsoAuto = { cameraUiActions.onIsoAuto() },
                    onKelvinAuto = { cameraUiActions.onKelvinAuto() },
                    onSensorFinished = { commitManualSensorCommand() },
                    onEvChange = { cameraUiActions.onEvChange(it) },
                    onEvFinished = { commitEvCommand() },
                    onFocusChange = { cameraUiActions.onFocusChange(it) },
                    onFocusFinished = { commitManualFocusCommand() },
                    onFocusAuto = { cameraUiActions.onFocusAuto() },
                    onFocusModeToggle = { selectProAfMode(if (proAfMode == "MF") "AF-S" else "MF") }
                )
            } else {
                CameraUi(
                    state = cameraUiState,
                    actions = cameraUiActions,
                    modifier = Modifier.fillMaxSize(),
                    leather = bgLeatherPainter,
                    logo = painterResource(if (lightUi) R.drawable.fujifilm_logo_black else R.drawable.fujifilm_logo_white),
                    preview = { lcdPreviewLayer(Modifier.fillMaxSize()) }
                )
            }
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val edgeInset = minOf(maxWidth, maxHeight) * 0.010f
                val edgeRadius = edgeInset * 2.0f
                Box(
                    Modifier.fillMaxSize().padding(edgeInset)
                        .border(
                            width = 1.15.dp,
                            color = Color(0xB59AA2A5),
                            shape = RoundedCornerShape(edgeRadius)
                        )
                )
            }
            AnimatedVisibility(
                visible = interfaceTransitionMessage.isNotBlank(),
                enter = fadeIn(tween(if (performanceMode) 65 else 110)),
                exit = fadeOut(tween(if (performanceMode) 65 else 110)),
                modifier = Modifier.fillMaxSize()
            ) {
                CameraModeIrisTransition(
                    message = interfaceTransitionMessage,
                    irisVisible = interfaceTransitionIrisVisible,
                    showTitle = interfaceTransitionTextVisible,
                    performanceMode = performanceMode,
                    modifier = Modifier.fillMaxSize()
                )
            }
            NightShotTonePadReview(
                visible = nightShotTonePadVisible && nightShotMode == "night" && mode == "Pro",
                activeFilter = activeFilter,
                onRecipeChanged = {
                    CameraLutPreviewEffect.updateRecipe(
                        context,
                        previewView,
                        activeFilter,
                        digitalZoomPreviewEffect.currentRenderEffect()
                    )
                },
                onDismiss = {
                    nightShotTonePadVisible = false
                },
                modifier = Modifier.fillMaxSize().padding(start = 56.dp)
            )
                AnimatedVisibility(
            visible = showQuick,
            enter = AnimaT.enter(
                performanceMode = performanceMode,
                reducedMotion = dispReducedMotion
            ),
            exit = AnimaT.exit(
                performanceMode = performanceMode,
                reducedMotion = dispReducedMotion
            ),
            modifier = Modifier.align(if (uiIsLandscape) Alignment.TopEnd else Alignment.TopCenter)
                .padding(start = 10.dp, end = 10.dp, top = if (uiIsLandscape) 8.dp else 64.dp)
        ) {
            QuickPanel(
                ratioIdx = ratioIdx,
                onRatio = { changeAspectRatio(it) },
                deviceLandscape = isLandscape,
                ultraHdr = ultraHdr,
                onUltraHdr = {
                    val activeCamera = camera
                    val supported = Build.VERSION.SDK_INT >= 34 && activeCamera != null && runCatching {
                        ImageCapture.getImageCaptureCapabilities(activeCamera.cameraInfo)
                            .supportedOutputFormats.contains(ImageCapture.OUTPUT_FORMAT_JPEG_ULTRA_HDR)
                    }.getOrDefault(false)
                    if (!ultraHdr && !supported) {
                        localizedToast(context, "Camera/API này không hỗ trợ chụp JPEG Ultra HDR.", Toast.LENGTH_LONG).show()
                    } else {
                        ultraHdr = !ultraHdr
                    }
                },
                metering = meteringModes[metering],
                onMetering = { metering = (metering + 1) % meteringModes.size },
                renderEngine = renderEngine,
                onRenderEngine = { renderEngine = if (renderEngine == "Performance") "Compatible" else "Performance" },
                livePhotoEnabled = livePhotoEnabled,
                onLivePhotoChanged = { enabled ->
                    livePhotoEnabled = enabled
                    if (enabled) {
                        nativeImageProcessingEnabled = false
                        appPrefs.edit().putBoolean("native_image_processing_enabled", false).apply()
                        showLunaNova = false
                        hdrBracketMode = false
                        focusBracketMode = false
                        if (nightShotMode != "off") {
                            nightShotMode = "off"
                            appPrefs.edit().putString("nightshot_mode", "off").apply()
                        }
                    }
                },
                nativeImageProcessingEnabled = nativeImageProcessingEnabled,
                onNativeImageProcessingChanged = { enabled ->
                    nativeImageProcessingEnabled = enabled
                    if (enabled) {
                        livePhotoEnabled = false
                        appPrefs.edit().putBoolean("live_photo_enabled", false).apply()
                        showLunaNova = false
                        // NightShot and Star Trails use the app's own multi-frame pipeline, not the OEM still-photo path.
                        if (nightShotMode != "off") {
                            nightShotMode = "off"
                            appPrefs.edit().putString("nightshot_mode", "off").apply()
                        }
                    }
                },
                faceTrackingMode = faceTrackingMode,
                onFaceTrackingModeChanged = { nextMode ->
                    if (nextMode in setOf("off", "face", "face_eye")) {
                        faceTrackingMode = nextMode
                    }
                },
                onToolbox = { showQuick = false; onOpenToolbox() },
                onWatermarkPanel = { showQuick = false; onOpenWatermarkPanel() },
                watermarkEnabled = WatermarkPreferences.isEnabled(appPrefs),
                watermarkLayoutLabel = when (WatermarkLayoutType.fromPreference(appPrefs.getString("watermark_template", "bar"))) {
                    WatermarkLayoutType.BAR -> stringResource(R.string.watermark_layout_bar)
                    WatermarkLayoutType.CAPTION -> stringResource(R.string.watermark_layout_caption)
                    WatermarkLayoutType.GALLERY -> stringResource(R.string.watermark_layout_gallery)
                    WatermarkLayoutType.BLACK -> stringResource(R.string.watermark_layout_black)
                    WatermarkLayoutType.DOT_LIGHT -> stringResource(R.string.watermark_layout_dot_light)
                    WatermarkLayoutType.DOT_DARK -> stringResource(R.string.watermark_layout_dot_dark)
                    WatermarkLayoutType.SPLIT -> stringResource(R.string.watermark_layout_split)
                    WatermarkLayoutType.PALETTE -> stringResource(R.string.watermark_layout_palette)
                    WatermarkLayoutType.FILM_FRAME -> stringResource(R.string.watermark_layout_film_frame)
                },
                onContentManagement = { showQuick = false; onOpenContentManagement() },
                onSettings = { showQuick = false; onOpenSettings() },
                onDismiss = { showQuick = false },
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (starTrailCaptureInProgress) {
            Box(
                Modifier.fillMaxWidth().align(Alignment.TopCenter).padding(top = 86.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clip(RoundedCornerShape(20.dp))
                        .background(Color(0xE61A1A1A))
                        .padding(horizontal = 26.dp, vertical = 24.dp)
                ) {
                    FujiIconGlyph("moon", Modifier.size(38.dp), FujiSkin.orange)
                    Text("ĐANG GHI STAR TRAILS", color = Color.White, fontSize = 16.sp,
                        fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp))
                    Text(
                        starTrailFrameCount.toString() + " khung hình đã chụp",
                        color = FujiSkin.orange,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    Text(
                        "%02d:%02d".format(Locale.US, starTrailElapsedSeconds / 60, starTrailElapsedSeconds % 60) +
                            " · " + starTrailExposureStatus,
                        color = CamColors.Sub,
                        fontSize = 10.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 5.dp)
                    )
                    Text("Giữ máy cố định · nhấn nút chụp lần nữa để dừng sau khung hiện tại",
                        color = CamColors.Sub, fontSize = 11.sp,
                        textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
                    Text("Khuyên dùng tripod; camera hỗ trợ manual sensor mới dùng được 1–8 giây thật",
                        color = CamColors.Sub, fontSize = 10.sp,
                        textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
        if (showLunaNova && !nativeImageProcessingEnabled && !livePhotoEnabled) {
            LunaNovaBottomSheet(
                onDismiss = { showLunaNova = false },
                nightShotEnabled = nightShotMode == "night",
                nightShotDurationSeconds = nightShotDurationSeconds,
                onNightShotDurationChange = { seconds ->
                    nightShotDurationSeconds = seconds.coerceIn(3, 10)
                    appPrefs.edit().putInt("nightshot_duration_seconds", nightShotDurationSeconds).apply()
                },
                onNightShotToggle = { enabled ->
                    if (enabled && lunaNovaMode != LunaNovaCapturePolicy.MODE_OFF) {
                        lunaNovaMode = LunaNovaCapturePolicy.MODE_OFF
                        appPrefs.edit().putString("lunanova_mode", "off").apply()
                    }
                    nightShotMode = if (enabled) "night" else "off"
                    if (enabled && nightShotDurationSeconds !in listOf(3, 5, 10)) nightShotDurationSeconds = 5
                    appPrefs.edit()
                        .putString("nightshot_mode", nightShotMode)
                        .putInt("nightshot_duration_seconds", nightShotDurationSeconds)
                        .apply()
                    showLunaNova = false
                    modeActivationMessage = null
                },
                selectedMode = lunaNovaMode,
                modelStatus = lunaNovaAiModelStatus,
                onSelectedModeChange = { selected ->
                    if (selected != LunaNovaCapturePolicy.MODE_OFF && nightShotMode != "off") {
                        modeActivationMessage = "NIGHT SHOT ĐANG HOẠT ĐỘNG\\nTắt Night Shot để sử dụng Nova 1."
                    } else {
                        lunaNovaMode = LunaNovaCapturePolicy.normalizeMode(selected)
                        appPrefs.edit().putString("lunanova_mode", lunaNovaMode).apply()
                        if (lunaNovaMode == LunaNovaCapturePolicy.MODE_NOVA_1) {
                            showLunaNova = false
                            modeActivationMessage = "LUNA NOVA 1 · 60MP ĐÃ KÍCH HOẠT"
                        }
                    }
                }
            )
        }

        if (modeActivationMessage != null) {
            androidx.compose.ui.window.Dialog(
                onDismissRequest = { },
                properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
            ) {
                Box(
                    Modifier.fillMaxSize()
                        .graphicsLayer { alpha = modeActivationAlpha.value }
                        .background(Color.Transparent)
                        .padding(top = 24.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Row(
                        Modifier.clip(RoundedCornerShape(16.dp))
                            .background(Color(0xE91A252B))
                            .border(1.dp, Color(0xFF46D9E8), RoundedCornerShape(16.dp))
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FujiIconGlyph("moon", Modifier.size(24.dp), Color(0xFF75E7F0))
                        Spacer(Modifier.width(12.dp))
                        Text(
                            modeActivationMessage.orEmpty(),
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Start
                        )
                    }
                }
            }
        }
        if (ratioTransitionInProgress) {
            Box(
                Modifier.fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.02f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { }
            )
        }
        }
    }
}


@Composable
private fun LensTransitionOverlay(
    visible: Boolean,
    lensLabel: String,
    performanceMode: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val transitionMillis = when {
        reducedMotion -> 0
        performanceMode -> 80
        else -> 120
    }
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(tween(transitionMillis)) + scaleIn(
            initialScale = if (reducedMotion) 1f else 0.94f,
            animationSpec = tween(transitionMillis, easing = FastOutSlowInEasing)
        ),
        exit = fadeOut(tween(transitionMillis)) + scaleOut(
            targetScale = if (reducedMotion) 1f else 0.98f,
            animationSpec = tween(transitionMillis, easing = FastOutSlowInEasing)
        )
    ) {
        Column(
            Modifier.background(Color(0xFF080B0C))
                .border(1.dp, Color(0xFF536C6E))
                .padding(horizontal = 22.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(stringResource(R.string.camera_lens_transition), color = Color(0xFFBDBDBD), fontSize = 9.sp,
                letterSpacing = 1.5.sp)
            Text(lensLabel, color = FujiSkin.orange,
                fontSize = 17.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp))
        }
    }
}

private val DEFAULT_FILM_LOOK_PALETTE = listOf(
    Color(0xFF20272D), Color(0xFF54788B), Color(0xFFB58C69),
    Color(0xFFD7B58D), Color(0xFFE6D9C5)
)

@Composable
private fun rememberFilmLookPalette(preset: String): List<Color> {
    val context = LocalContext.current
    val palette by produceState(
        initialValue = DEFAULT_FILM_LOOK_PALETTE,
        key1 = context,
        key2 = preset
    ) {
        value = withContext(Dispatchers.Default) {
            val cube = runCatching { readCameraLookLut(context, preset) }.getOrNull()
                ?: return@withContext DEFAULT_FILM_LOOK_PALETTE
            val samples = arrayOf(
                floatArrayOf(0.10f, 0.16f, 0.24f),
                floatArrayOf(0.34f, 0.22f, 0.16f),
                floatArrayOf(0.52f, 0.46f, 0.38f),
                floatArrayOf(0.72f, 0.80f, 0.58f),
                floatArrayOf(0.94f, 0.82f, 0.66f)
            )
            val output = FloatArray(3)
            samples.map { sample ->
                cube.sampleInto(sample[0], sample[1], sample[2], output)
                Color(output[0], output[1], output[2])
            }
        }
    }
    return palette
}

@Composable
private fun FilmRollSpoolIcon(
    shortName: String,
    accent: Color,
    selected: Boolean
) {
    Box(
        Modifier.width(28.dp).height(44.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF080A0B))
            .border(
                if (selected) 1.5.dp else 1.dp,
                if (selected) FujiSkin.orange else Color(0xFF778084),
                RoundedCornerShape(4.dp)
            )
            .padding(horizontal = 3.dp, vertical = 2.dp)
    ) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                repeat(4) {
                    Box(Modifier.size(3.dp).background(Color(0xFF9CA4A7), RoundedCornerShape(1.dp)))
                }
            }
            Box(
                Modifier.weight(1f).fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFFE0E3E4), Color(0xFF747B7F), Color(0xFFB9BEC0))
                        )
                    )
            ) {
                Box(
                    Modifier.fillMaxWidth().height(5.dp).align(Alignment.TopCenter)
                        .background(accent)
                )
                Text(
                    shortName.take(5).uppercase(Locale.ROOT),
                    color = Color(0xFF111416),
                    fontSize = 6.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    modifier = Modifier.width(40.dp).height(9.dp)
                        .align(Alignment.Center)
                        .graphicsLayer { rotationZ = -90f },
                    textAlign = TextAlign.Center
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                repeat(4) {
                    Box(Modifier.size(3.dp).background(Color(0xFF9CA4A7), RoundedCornerShape(1.dp)))
                }
            }
        }
    }
}

@Composable
private fun FilterLookPreviewImage(
    source: Bitmap,
    preset: String,
    modifier: Modifier,
    maxDimension: Int,
    previewRevision: Int = 0
) {
    val context = LocalContext.current
    val renderedState by produceState(
        initialValue = Pair(false, null as ImageBitmap?),
        source,
        preset,
        maxDimension,
        previewRevision
    ) {
        val rendered = withContext(Dispatchers.Default) {
            renderCameraLookPreview(context, source, preset, maxDimension)
        }
        value = true to rendered?.asImageBitmap()
    }
    val preview = renderedState.second
    when {
        preview != null -> {
            Image(
                bitmap = preview,
                contentDescription = "$preset preview",
                modifier = modifier,
                contentScale = ContentScale.Crop
            )
        }
        renderedState.first -> {
            Box(
                modifier.background(FujiSkin.lcd).border(1.dp, Color(0xFF344247)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Không thể tạo preview cho bộ lọc này",
                    color = CamColors.Sub,
                    fontSize = 10.sp
                )
            }
        }
        else -> {
            Box(modifier) {
                Image(
                    bitmap = source.asImageBitmap(),
                    contentDescription = "Preview source while rendering $preset",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Text(
                    "Đang tạo preview…",
                    color = Color.White,
                    fontSize = 9.sp,
                    modifier = Modifier.align(Alignment.BottomCenter)
                        .background(Color(0xAA000000))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun CompactFilterAdjustmentSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    onValueChange: (Float) -> Unit
) {
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val fraction = ((value - valueRange.start) /
        (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)).coerceIn(0f, 1f)
    Row(
        Modifier.fillMaxWidth().height(27.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            label,
            color = Color(0xFFD4D7D8),
            fontSize = 7.sp,
            maxLines = 1,
            modifier = Modifier.width(76.dp)
        )
        Box(
            Modifier.weight(1f).height(18.dp)
                .pointerInput(valueRange) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        latestOnValueChange(
                            filterSliderValueFromPosition(
                                down.position.x,
                                size.width.toFloat(),
                                valueRange
                            )
                        )
                        var tracking = true
                        while (tracking) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            latestOnValueChange(
                                filterSliderValueFromPosition(
                                    change.position.x,
                                    size.width.toFloat(),
                                    valueRange
                                )
                            )
                            change.consume()
                            tracking = change.pressed
                        }
                    }
                }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val centerY = size.height / 2f
                drawLine(
                    Color(0xFF9CA5A6),
                    Offset(0f, centerY),
                    Offset(size.width, centerY),
                    strokeWidth = 2.dp.toPx()
                )
                drawCircle(
                    FujiSkin.orange,
                    radius = 4.dp.toPx(),
                    center = Offset(size.width * fraction, centerY)
                )
            }
        }
        Text(
            valueLabel,
            color = Color.White,
            fontSize = 7.sp,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.width(34.dp)
        )
    }
}

@Composable
private fun FilterLookDialog(
    previewSource: Bitmap,
    activeFilter: String,
    onDismiss: () -> Unit,
    onSelectFilter: (String) -> Unit,
    onRecipeChanged: () -> Unit,
    onPreviewColorTest: () -> Unit
) {
    val context = LocalContext.current
    val preferencesContext = remember(context) { context.findHostActivity() ?: context }
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp
    val dialogMaxHeight = (configuration.screenHeightDp * if (isLandscape) 0.94f else 0.84f).dp
    val previewHeight = if (isLandscape) 112.dp else 150.dp
    val landscapePanelWidth = (configuration.screenWidthDp * Tuning.FILM_ROLL_PANEL_WIDTH_FRACTION)
        .coerceIn(Tuning.FILM_ROLL_PANEL_MIN_WIDTH_DP, Tuning.FILM_ROLL_PANEL_MAX_WIDTH_DP).dp
    val scope = rememberCoroutineScope()
    var importedLuts by remember { mutableStateOf(loadCustomCameraLuts(context)) }
    var filterSearch by remember { mutableStateOf("") }
    var compactSearchExpanded by remember { mutableStateOf(false) }
    var selectedLookCategory by remember { mutableStateOf("all") }
    var activeLutIds by remember { mutableStateOf(activeCustomCameraLutIds(context)) }
    var isImportingLut by remember { mutableStateOf(false) }
    var showingOriginal by remember { mutableStateOf(false) }
    var showAdjustmentControls by remember { mutableStateOf(false) }
    var showTonePad by remember { mutableStateOf(true) }
    var customPreviewRevision by remember { mutableIntStateOf(0) }
    val recipePrefs = remember(preferencesContext) {
        preferencesContext.getSharedPreferences("fujifilm_settings", Context.MODE_PRIVATE)
    }
    var customHighlights by remember {
        mutableFloatStateOf(recipePrefs.getFloat("film_custom_highlight", 0f).coerceIn(-1f, 1f))
    }
    var customShadows by remember {
        mutableFloatStateOf(recipePrefs.getFloat("film_custom_shadow", 0f).coerceIn(-1f, 1f))
    }
    var customColorChrome by remember {
        mutableFloatStateOf(recipePrefs.getFloat("film_custom_color_chrome", 0f).coerceIn(0f, 1f))
    }
    var customSharpness by remember {
        mutableFloatStateOf(recipePrefs.getFloat("film_custom_sharpness", 0f).coerceIn(0f, 1f))
    }
    var customNoiseReduction by remember {
        mutableFloatStateOf(recipePrefs.getFloat("film_custom_noise_reduction", 0f).coerceIn(0f, 1f))
    }
    var filterIntensity by remember {
        mutableFloatStateOf(recipePrefs.getFloat("film_filter_intensity", 1f).coerceIn(0f, 1f))
    }
    var palettePoint by remember {
        mutableStateOf(
            Offset(
                ((recipePrefs.getFloat("film_custom_temperature", 0f).coerceIn(-1f, 1f) + 1f) / 2f),
                (0.5f - recipePrefs.getFloat("film_custom_tone", 0f).coerceIn(-1f, 1f) / 2f)
            )
        )
    }
    fun updatePalette(point: Offset) {
        val clamped = Offset(point.x.coerceIn(0f, 1f), point.y.coerceIn(0f, 1f))
        palettePoint = clamped
        val toneX = (clamped.x * 2f - 1f).coerceIn(-1f, 1f)
        val toneY = ((0.5f - clamped.y) * 2f).coerceIn(-1f, 1f)
        CrashContextDiagnostics.recordUiEvent(
            "TONE_DRAG Sáng=${"%+.2f".format(Locale.US, toneY)} Đậm=${"%+.2f".format(Locale.US, toneX)}"
        )
        recipePrefs.edit()
            .putFloat("film_custom_temperature", toneX)
            .putFloat("film_custom_tone", toneY)
            .apply()
        customPreviewRevision++
        onRecipeChanged()
    }
    fun persistRecipeValue(key: String, value: Float) {
        recipePrefs.edit().putFloat(key, value).apply()
        customPreviewRevision++
        onRecipeChanged()
    }
    fun resetColorControls() {
        customHighlights = 0f
        customShadows = 0f
        customColorChrome = 0f
        customSharpness = 0f
        customNoiseReduction = 0f
        filterIntensity = 1f
        palettePoint = Offset(0.5f, 0.5f)
        recipePrefs.edit()
            .putFloat("film_custom_highlight", 0f)
            .putFloat("film_custom_shadow", 0f)
            .putFloat("film_custom_color_chrome", 0f)
            .putFloat("film_custom_sharpness", 0f)
            .putFloat("film_custom_noise_reduction", 0f)
            .putFloat("film_filter_intensity", 1f)
            .putFloat("film_custom_temperature", 0f)
            .putFloat("film_custom_tone", 0f)
            .apply()
        customPreviewRevision++
        onRecipeChanged()
        Toast.makeText(context, "Đã đặt lại chỉnh màu", Toast.LENGTH_SHORT).show()
    }
    val adjustmentControls: @Composable (Modifier) -> Unit = { adjustmentModifier ->
        Column(
            adjustmentModifier.fillMaxWidth().background(Color(0xFF25292A))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            CompactFilterAdjustmentSlider(
                "Vùng sáng",
                customHighlights, -1f..1f, "%+.2f".format(Locale.US, customHighlights)
            ) { customHighlights = it; persistRecipeValue("film_custom_highlight", it) }
            CompactFilterAdjustmentSlider(
                "Vùng tối",
                customShadows, -1f..1f, "%+.2f".format(Locale.US, customShadows)
            ) { customShadows = it; persistRecipeValue("film_custom_shadow", it) }
            CompactFilterAdjustmentSlider(
                "Color Chrome",
                customColorChrome, 0f..1f, "%.2f".format(Locale.US, customColorChrome)
            ) { customColorChrome = it; persistRecipeValue("film_custom_color_chrome", it) }
            CompactFilterAdjustmentSlider(
                "Độ nét",
                customSharpness, 0f..1f, "${(customSharpness * 100f).roundToInt()}%"
            ) { customSharpness = it; persistRecipeValue("film_custom_sharpness", it) }
            CompactFilterAdjustmentSlider(
                "Giảm nhiễu",
                customNoiseReduction, 0f..1f, "${(customNoiseReduction * 100f).roundToInt()}%"
            ) { customNoiseReduction = it; persistRecipeValue("film_custom_noise_reduction", it) }
        }
    }

    val lutPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                isImportingLut = true
                try {
                    val imported = withContext(Dispatchers.IO) {
                        importCustomCameraLuts(context, uri)
                    }
                    importedLuts = loadCustomCameraLuts(context)
                    activeLutIds = activeCustomCameraLutIds(context)
                    Toast.makeText(
                        context,
                        "Đã nhập và bật " + imported.size + " LUT.",
                        Toast.LENGTH_LONG
                    ).show()
                } catch (failure: Throwable) {
                    Toast.makeText(
                        context,
                        "Import LUT thất bại: " + (failure.message ?: "không rõ lỗi"),
                        Toast.LENGTH_LONG
                    ).show()
                } finally {
                    isImportingLut = false
                }
            }
        }
    }

    // The 95 selectable legacy film looks are generated from app-authored recipes.
    // The optional 41-entry external pack is additive and never gates the base catalog.
    val legacyLookDefinitions = builtInCameraLookPresetDefinitions
    val packedLuts = if (hasBuiltInCameraLutPack(context)) {
        builtInCameraLutDefinitions
    } else {
        emptyList()
    }
    val activeCustomLuts = importedLuts.filter {
        activeLutIds.contains(it.id) && !it.category.startsWith("RAW/Log")
    }
    val legacyLookEntries = legacyLookDefinitions.map {
        it.categoryId to builtInCameraLookPreset(it.id)
    }
    val packedLookEntries = packedLuts.map {
        it.categoryId to builtInCameraLutPreset(it.id)
    }
    val customLookEntries = activeCustomLuts.map {
        customCameraLookCategoryId(it.category) to customCameraLutPreset(it.id)
    }
    // Licensed imports must win duplicate display names in the look manager as well
    // as the compact camera dropdown; otherwise the old LUT remains selectable first.
    val categoryByLookPreset = (legacyLookEntries + packedLookEntries + customLookEntries)
        .associateBy { it.second }
    val prioritizedLookPresets = mergeCameraLookPresetsPreferImported(
        builtIn = (legacyLookEntries + packedLookEntries).map { (_, preset) ->
            preset to cameraLookDisplayName(context, preset)
        },
        imported = customLookEntries.map { (_, preset) ->
            preset to cameraLookDisplayName(context, preset)
        }
    )
    val allLookEntries = listOf("all" to "None") + prioritizedLookPresets.mapNotNull { (preset, _) ->
        categoryByLookPreset[preset]
    }
    val lookCategories = buildList {
        add(CameraLookCategory("all", R.string.filter_category_all))
        legacyLookDefinitions.forEach { look ->
            add(CameraLookCategory(look.categoryId, customLabel = look.categoryName))
        }
        packedLuts.forEach { lut ->
            add(CameraLookCategory(lut.categoryId, customLabel = lut.categoryName))
        }
        activeCustomLuts.forEach { lut ->
            add(CameraLookCategory(customCameraLookCategoryId(lut.category), customLabel = lut.category))
        }
    }.distinctBy { it.id }
    val visiblePresets = allLookEntries
        .filter { selectedLookCategory == "all" || it.first == selectedLookCategory }
        .map { it.second }
        .filter {
            filterSearch.isBlank() ||
                cameraLookDisplayName(context, it).contains(filterSearch.trim(), ignoreCase = true)
        }
    val activeFilterName = cameraLookDisplayName(context, activeFilter)
    val totalFilterCount = allLookEntries.count { it.second != "None" }
    val visibleFilterCount = visiblePresets.count { it != "None" }

    val previewPane: @Composable (Modifier) -> Unit = { paneModifier ->
        Box(
            paneModifier.fillMaxWidth()
                .then(if (isLandscape) Modifier.fillMaxHeight() else Modifier.height(previewHeight))
                .clip(RoundedCornerShape(3.dp)).background(FujiSkin.lcd)
                .border(1.dp, Color(0xFF758084), RoundedCornerShape(3.dp))
                .pointerInput(activeFilter) {
                    detectTapGestures(
                        onPress = {
                            showingOriginal = true
                            tryAwaitRelease()
                            showingOriginal = false
                        }
                    )
                }
        ) {
            FilterLookPreviewImage(
                source = previewSource,
                preset = if (showingOriginal) "None" else activeFilter,
                modifier = Modifier.fillMaxSize(),
                maxDimension = 480,
                previewRevision = customPreviewRevision
            )
            Text(
                if (showingOriginal) "ẢNH GỐC · THẢ ĐỂ XEM LỌC" else "GIỮ ĐỂ XEM ẢNH GỐC",
                color = Color.White,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.TopStart)
                    .background(Color(0xBB050708)).padding(horizontal = 7.dp, vertical = 5.dp)
            )
            if (activeFilter != "None") {
                Text(
                    activeFilterName,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.BottomStart)
                        .background(Color(0xAA000000)).padding(horizontal = 8.dp, vertical = 5.dp)
                )
            }
        }
    }
    val searchPane: @Composable (Modifier) -> Unit = { paneModifier ->
        FujiSearchField(
            value = filterSearch,
            onValueChange = { filterSearch = it },
            modifier = paneModifier.fillMaxWidth(),
            placeholder = stringResource(R.string.filter_search_placeholder)
        )
    }
    val importPane: @Composable (Modifier) -> Unit = { paneModifier ->
        Row(
            paneModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End
        ) {
            FujiKey(
                if (isImportingLut) stringResource(R.string.filter_lut_importing)
                else stringResource(R.string.filter_lut_import),
                onClick = { if (!isImportingLut) lutPicker.launch(arrayOf("*/*")) },
                enabled = !isImportingLut,
                modifier = Modifier.width(82.dp)
            )
        }
    }
    val categoryPane: @Composable (Modifier) -> Unit = { paneModifier ->
        if (isLandscape) {
            Column(
                paneModifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                lookCategories.forEach { category ->
                    val label = category.labelResource?.let { stringResource(it) }
                        ?: category.customLabel.orEmpty()
                    val selected = selectedLookCategory == category.id
                    Box(
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (selected) Color(0xFF303A38) else Color(0xFF14191A))
                            .border(
                                1.dp,
                                if (selected) FujiSkin.orange else Color(0xFF3B4649),
                                RoundedCornerShape(4.dp)
                            )
                            .animaTClickable { selectedLookCategory = category.id }
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Text(
                            label,
                            color = if (selected) FujiSkin.orange else Color(0xFFE2E7E7),
                            fontSize = 9.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 2
                        )
                    }
                }
            }
        } else {
            Row(
                paneModifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 7.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                lookCategories.forEach { category ->
                    val label = category.labelResource?.let { stringResource(it) }
                        ?: category.customLabel.orEmpty()
                    FujiChip(
                        text = label,
                        selected = selectedLookCategory == category.id,
                        onClick = { selectedLookCategory = category.id }
                    )
                }
            }
        }
    }
    val presetGrid: @Composable (Modifier) -> Unit = { listModifier ->
        if (isLandscape) {
            LazyColumn(listModifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                items(visiblePresets, key = { it }) { preset ->
                    val selected = activeFilter == preset
                    val itemName = cameraLookDisplayName(context, preset)
                    val palette = rememberFilmLookPalette(preset)
                    Row(
                        Modifier.fillMaxWidth()
                            .height(Tuning.FILM_ROLL_FILTER_ROW_HEIGHT_DP.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) Color(0xFF292C2E) else Color(0xFF1C1E20))
                            .border(
                                if (selected) 1.5.dp else 1.dp,
                                if (selected) FujiSkin.orange else Color(0xFF343A3D),
                                RoundedCornerShape(14.dp)
                            )
                            .animaTClickable { onSelectFilter(preset) }
                            .padding(horizontal = 5.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        FilmRollSpoolIcon(
                            shortName = itemName,
                            accent = palette.getOrElse(2) { FujiSkin.orange },
                            selected = selected
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                itemName,
                                color = if (selected) Color.White else Color(0xFFE7E8E8),
                                fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text("Mô phỏng màu phim · LUT 3D", color = Color(0xFF9EA4A7), fontSize = 11.sp, maxLines = 1)
                            Box(
                                Modifier.fillMaxWidth(0.60f).height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(Brush.horizontalGradient(palette))
                            )
                        }
                        if (selected) {
                            Text("✓", color = FujiSkin.orange, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 2.dp))
                        }
                    }
                }
            }
        } else {
            LazyColumn(listModifier, verticalArrangement = Arrangement.spacedBy(0.dp)) {
                items(visiblePresets.chunked(2), key = { pair -> pair.firstOrNull() ?: "empty" }) { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { preset ->
                            val selected = activeFilter == preset
                            val itemName = cameraLookDisplayName(context, preset)
                            Column(
                                Modifier.weight(1f).padding(bottom = 8.dp).clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFF15191A))
                                    .border(1.dp, if (selected) FujiSkin.orange else Color(0xFF3C4649), RoundedCornerShape(4.dp))
                                    .animaTClickable { onSelectFilter(preset) }.padding(6.dp)
                            ) {
                                Box(Modifier.fillMaxWidth().height(76.dp).clip(RoundedCornerShape(2.dp))
                                    .background(Color(0xFF070909))
                                    .border(1.dp, if (selected) FujiSkin.orange else Color(0xFF687277), RoundedCornerShape(2.dp))) {
                                    FilterLookPreviewImage(source = previewSource, preset = preset, modifier = Modifier.fillMaxSize(), maxDimension = 192)
                                }
                                Text(itemName, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
                                    maxLines = 1, modifier = Modifier.padding(top = 5.dp))
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        if (isLandscape) {
            val compact = configuration.screenHeightDp < 440
            Box(Modifier.fillMaxSize().padding(end = 8.dp, top = 4.dp, bottom = 4.dp), contentAlignment = Alignment.CenterEnd) {
                Column(
                    Modifier.width(landscapePanelWidth).fillMaxHeight().clip(RoundedCornerShape(24.dp))
                        .background(Color(0xF50A0C0D)).border(1.dp, Color(0xFF465054), RoundedCornerShape(28.dp))
                        .padding(horizontal = 7.dp, vertical = 5.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(Modifier.fillMaxWidth().height(36.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Cuộn phim", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.weight(1f))
                        Box(Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onDismiss), contentAlignment = Alignment.Center) {
                            Text("×", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                    Row(Modifier.fillMaxWidth().height(36.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (compact && !compactSearchExpanded) {
                            Box(
                                Modifier.size(36.dp).clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF202426)).clickable { compactSearchExpanded = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(Modifier.size(18.dp)) {
                                    drawCircle(Color.White, radius = size.minDimension * 0.30f,
                                        center = Offset(size.width * 0.40f, size.height * 0.40f),
                                        style = Stroke(width = 1.7.dp.toPx()))
                                    drawLine(Color.White, Offset(size.width * 0.62f, size.height * 0.62f),
                                        Offset(size.width * 0.92f, size.height * 0.92f),
                                        strokeWidth = 1.7.dp.toPx(), cap = StrokeCap.Round)
                                }
                            }
                        } else {
                            Box(Modifier.weight(1f)) { searchPane(Modifier.fillMaxWidth()) }
                            if (compact) {
                                Box(Modifier.size(24.dp).clickable { compactSearchExpanded = false }, contentAlignment = Alignment.Center) {
                                    Text("×", color = Color.White, fontSize = 17.sp)
                                }
                            }
                        }
                        Box(Modifier.width(74.dp)) { importPane(Modifier.fillMaxWidth()) }
                    }
                    Row(Modifier.fillMaxWidth().height(32.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        lookCategories.forEach { category ->
                            val label = category.labelResource?.let { stringResource(it) } ?: category.customLabel.orEmpty()
                            Box(Modifier.height(32.dp), contentAlignment = Alignment.Center) {
                                FujiChip(label, selectedLookCategory == category.id, { selectedLookCategory = category.id })
                            }
                        }
                    }
                    Text("$visibleFilterCount / $totalFilterCount bộ lọc", color = FujiSkin.lcdGreen, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    if (configuration.screenHeightDp >= 620) {
                        Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(Modifier.weight(1f).fillMaxWidth()) { presetGrid(Modifier.fillMaxSize()) }
                            FilmTonePad(
                                activeFilter = activeFilter,
                                point = palettePoint,
                                intensity = filterIntensity,
                                valueLabel = "Sáng " + "%+.2f".format(Locale.US, recipePrefs.getFloat("film_custom_tone", 0f)) + " · Đậm " + "%+.2f".format(Locale.US, recipePrefs.getFloat("film_custom_temperature", 0f)),
                                modifier = Modifier.width(150.dp),
                                onPointChange = { updatePalette(it) },
                                onIntensityChange = { filterIntensity = it; persistRecipeValue("film_filter_intensity", it) }
                            )
                        }
                    } else {
                        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.weight(1.08f).fillMaxHeight()) { presetGrid(Modifier.fillMaxSize()) }
                            Box(Modifier.weight(0.92f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                                FilmTonePad(
                                    activeFilter = activeFilter,
                                    point = palettePoint,
                                    intensity = filterIntensity,
                                    valueLabel = "Sáng " + "%+.2f".format(Locale.US, recipePrefs.getFloat("film_custom_tone", 0f)) + " · Đậm " + "%+.2f".format(Locale.US, recipePrefs.getFloat("film_custom_temperature", 0f)),
                                    onPointChange = { updatePalette(it) },
                                    onIntensityChange = { filterIntensity = it; persistRecipeValue("film_filter_intensity", it) }
                                )
                            }
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().height(27.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF202526)).padding(horizontal = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Chỉnh màu", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("Thử màu", color = FujiSkin.lcdGreen, fontSize = 8.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable(onClick = onPreviewColorTest).padding(horizontal = 4.dp))
                        Text("Đặt lại", color = FujiSkin.orange, fontSize = 8.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { resetColorControls() }.padding(horizontal = 4.dp))
                        Text(if (showAdjustmentControls) "−" else "+", color = FujiSkin.lcdGreen, fontSize = 13.sp, modifier = Modifier.clickable { showAdjustmentControls = !showAdjustmentControls })
                    }
                    if (showAdjustmentControls) {
                        Box(Modifier.heightIn(max = if (compact) 86.dp else 122.dp).verticalScroll(rememberScrollState())) {
                            adjustmentControls(Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        } else {
            FujiPanel(
                title = stringResource(R.string.film_filters_title),
                modifier = Modifier.fillMaxWidth(0.97f).heightIn(max = dialogMaxHeight),
                onBack = onDismiss
            ) {
                Text(
                    if (activeFilter == "None") stringResource(R.string.filter_preview_original) else stringResource(R.string.filter_preview_name, activeFilterName),
                    color = FujiSkin.lcdGreen, fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 5.dp)
                )
                previewPane(Modifier.fillMaxWidth().height(140.dp))
                searchPane(Modifier)
                importPane(Modifier)
                categoryPane(Modifier)
                Text("$visibleFilterCount / $totalFilterCount bộ lọc", color = FujiSkin.lcdGreen, fontSize = 9.sp)
                presetGrid(Modifier.weight(1f))
                FilmTonePad(
                    activeFilter = activeFilter,
                    point = palettePoint,
                    intensity = filterIntensity,
                    valueLabel = "Sáng ${"%+.2f".format(Locale.US, recipePrefs.getFloat("film_custom_tone", 0f))} · Đậm ${"%+.2f".format(Locale.US, recipePrefs.getFloat("film_custom_temperature", 0f))}",
                    onPointChange = { updatePalette(it) },
                    onIntensityChange = {
                        filterIntensity = it
                        persistRecipeValue("film_filter_intensity", it)
                    }
                )
                Row(
                    Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF202526))
                        .clickable { showAdjustmentControls = !showAdjustmentControls }
                        .padding(horizontal = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(R.string.filter_adjustments_title),
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "Đặt lại",
                        color = FujiSkin.orange,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { resetColorControls() }.padding(horizontal = 5.dp)
                    )
                    Text(
                        if (showAdjustmentControls) "−" else "+",
                        color = FujiSkin.lcdGreen,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (showAdjustmentControls) adjustmentControls(Modifier.fillMaxWidth())
                FujiKey(
                    "Thử màu preview",
                    onClick = onPreviewColorTest,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

}

@Composable
private fun NightShotTonePadReview(
    visible: Boolean,
    activeFilter: String,
    onRecipeChanged: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val preferencesContext = remember(context) { context.findHostActivity() ?: context }
    val settings = remember(preferencesContext) {
        preferencesContext.getSharedPreferences("fujifilm_settings", Context.MODE_PRIVATE)
    }
    var point by remember(settings) {
        mutableStateOf(
            Offset(
                ((settings.getFloat("nightshot_tone_pad_x", 0f).coerceIn(-1f, 1f) + 1f) / 2f),
                (0.5f - settings.getFloat("nightshot_tone_pad_y", 0f).coerceIn(-1f, 1f) / 2f)
            )
        )
    }
    var intensity by remember(settings) {
        mutableFloatStateOf(settings.getFloat("nightshot_tone_pad_intensity", 1f).coerceIn(0f, 1f))
    }

    fun persistTonePoint(next: Offset) {
        val clamped = Offset(next.x.coerceIn(0f, 1f), next.y.coerceIn(0f, 1f))
        point = clamped
        val toneX = (clamped.x * 2f - 1f).coerceIn(-1f, 1f)
        val toneY = ((0.5f - clamped.y) * 2f).coerceIn(-1f, 1f)
        settings.edit()
            .putBoolean("nightshot_tone_pad_enabled", true)
            .putFloat("nightshot_tone_pad_x", toneX)
            .putFloat("nightshot_tone_pad_y", toneY)
            .apply()
        onRecipeChanged()
        CrashContextDiagnostics.recordUiEvent(
            "NIGHTSHOT_TONE_PAD x=${"%.2f".format(Locale.US, toneX)} y=${"%.2f".format(Locale.US, toneY)}"
        )
    }

    fun persistIntensity(next: Float) {
        intensity = next.coerceIn(0f, 1f)
        settings.edit()
            .putBoolean("nightshot_tone_pad_enabled", true)
            .putFloat("nightshot_tone_pad_intensity", intensity)
            .apply()
        onRecipeChanged()
    }

    BoxWithConstraints(modifier) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                scaleIn(initialScale = 0.94f, animationSpec = tween(200, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(150, easing = FastOutSlowInEasing)) +
                scaleOut(targetScale = 0.97f, animationSpec = tween(150, easing = FastOutSlowInEasing)),
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 180.dp)
        ) {
            Column(
                Modifier.width(174.dp)
                    .shadow(18.dp, RoundedCornerShape(15.dp))
                    .clip(RoundedCornerShape(15.dp))
                    .background(Color(0xF20D1214))
                    .border(1.dp, Color(0xFF68777C), RoundedCornerShape(15.dp))
                    .padding(7.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth().height(23.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "NIGHT SHOT · COLOR",
                        color = Color(0xFFE4ECEE),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                        maxLines = 1
                    )
                    Text(
                        "×",
                        color = Color(0xFFE4ECEE),
                        fontSize = 18.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.size(24.dp).clickable(onClick = onDismiss)
                    )
                }
                Text(
                    activeFilter,
                    color = FujiSkin.orange,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                FilmTonePad(
                    activeFilter = activeFilter,
                    point = point,
                    intensity = intensity,
                    valueLabel = "Sáng ${"%+.2f".format(Locale.US, settings.getFloat("nightshot_tone_pad_y", 0f))} · Đậm ${"%+.2f".format(Locale.US, settings.getFloat("nightshot_tone_pad_x", 0f))}",
                    modifier = Modifier.fillMaxWidth(),
                    onPointChange = ::persistTonePoint,
                    onIntensityChange = ::persistIntensity
                )
                Text(
                    "COLOR để đóng",
                    color = Color(0xFF89999E),
                    fontSize = 7.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun FilmTonePad(
    activeFilter: String,
    point: Offset,
    intensity: Float,
    valueLabel: String,
    onPointChange: (Offset) -> Unit,
    onIntensityChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestOnPointChange by rememberUpdatedState(onPointChange)
    val filterName = activeFilter.lowercase(Locale.ROOT)
    val gradientColors = when {
        filterName.contains("acros") || filterName.contains("mono") ||
            filterName.contains("tri_x") || filterName.contains("t_max") ->
            listOf(Color(0xFF22272B), Color(0xFF777D82), Color(0xFFE0E1DE))
        filterName.contains("gold") || filterName.contains("portra") ||
            filterName.contains("warm") || filterName.contains("nostalgic") ->
            listOf(Color(0xFF728DA4), Color(0xFFC6A477), Color(0xFFCE784B))
        filterName.contains("velvia") || filterName.contains("vivid") ->
            listOf(Color(0xFF496FA4), Color(0xFF9A668F), Color(0xFFD07A40))
        else ->
            listOf(Color(0xFF688EA7), Color(0xFF9B9A83), Color(0xFFB86F4C))
    }

    Column(
        modifier.fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF202426))
            .border(1.dp, Color(0xFF596164), RoundedCornerShape(20.dp))
            .padding(7.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            Modifier.fillMaxWidth()
                .aspectRatio(1.08f)
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.horizontalGradient(gradientColors))
                .border(2.dp, Color(0xFFE6E8E7), RoundedCornerShape(20.dp))
                .pointerInput(Unit) {
                    var lastTapUptimeMillis = 0L
                    var lastTapPosition = Offset.Unspecified
                    val touchSlop = viewConfiguration.touchSlop
                    val doubleTapTimeout = viewConfiguration.doubleTapTimeoutMillis
                    fun normalized(position: Offset): Offset = Offset(
                        (position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                        (position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                    )
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        var dragging = false
                        var finished = false
                        while (!finished) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                if (!dragging) {
                                    val now = change.uptimeMillis
                                    val tapPosition = normalized(change.position)
                                    val isDoubleTap = lastTapUptimeMillis > 0L &&
                                        now - lastTapUptimeMillis <= doubleTapTimeout &&
                                        (tapPosition - lastTapPosition).getDistance() <= 0.12f
                                    if (isDoubleTap) {
                                        latestOnPointChange(Offset(0.5f, 0.5f))
                                        lastTapUptimeMillis = 0L
                                        lastTapPosition = Offset.Unspecified
                                    } else {
                                        latestOnPointChange(tapPosition)
                                        lastTapUptimeMillis = now
                                        lastTapPosition = tapPosition
                                    }
                                }
                                change.consume()
                                finished = true
                            } else {
                                if (!dragging && (change.position - down.position).getDistance() > touchSlop) {
                                    dragging = true
                                    lastTapUptimeMillis = 0L
                                    lastTapPosition = Offset.Unspecified
                                }
                                if (dragging) {
                                    latestOnPointChange(normalized(change.position))
                                    change.consume()
                                }
                            }
                        }
                    }
                }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawRect(Brush.verticalGradient(listOf(
                    Color.White.copy(alpha = 0.14f),
                    Color.Transparent,
                    Color.Black.copy(alpha = 0.48f)
                )))
                val center = Offset(size.width * point.x, size.height * point.y)
                val nearRadius = 42.dp.toPx()
                for (row in 0..6) {
                    for (column in 0..8) {
                        val dot = Offset(
                            size.width * column / 8f,
                            size.height * row / 6f
                        )
                        val distance = (dot - center).getDistance()
                        val radius = if (distance < nearRadius) 2.0.dp.toPx() else 1.25.dp.toPx()
                        drawCircle(
                            Color.White.copy(alpha = if (distance < nearRadius) 0.92f else 0.58f),
                            radius,
                            dot
                        )
                    }
                }
                drawCircle(Color.Black.copy(alpha = 0.7f), 12.dp.toPx(), center)
                drawCircle(Color.White, 10.dp.toPx(), center)
                drawCircle(Color(0xFF303335), 11.dp.toPx(), center, style = Stroke(1.dp.toPx()))
            }
            Text(
                "Sáng",
                color = Color.White,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.TopCenter)
                    .background(Color(0x99000000), RoundedCornerShape(6.dp))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            )
            Text(
                "Tối",
                color = Color.White,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.BottomCenter)
                    .background(Color(0x99000000), RoundedCornerShape(6.dp))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            )
            Text(
                "Nhạt",
                color = Color.White,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.CenterStart)
                    .background(Color(0x99000000), RoundedCornerShape(6.dp))
                    .padding(horizontal = 4.dp, vertical = 3.dp)
            )
            Text(
                "Đậm",
                color = Color.White,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.CenterEnd)
                    .background(Color(0x99000000), RoundedCornerShape(6.dp))
                    .padding(horizontal = 4.dp, vertical = 3.dp)
            )
        }
        Text(
            valueLabel,
            color = Color(0xFFE8E9E8),
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
        CompactFilterAdjustmentSlider(
            "Cường độ",
            intensity,
            0f..1f,
            "${(intensity * 100f).roundToInt()}%",
            onIntensityChange
        )
    }
}

// Filter groups include the original brand/film looks which were previously hidden
// when the picker was flattened into a single "Bộ lọc" category.
private data class CameraLookGroup(
    val id: String,
    val labelResource: Int,
    val presets: List<String>
)

private data class CameraLookCategory(
    val id: String,
    val labelResource: Int? = null,
    val customLabel: String? = null
)

private fun customCameraLookCategoryId(label: String): String {
    val slug = label.lowercase(Locale.ROOT)
        .replace(Regex("[^a-z0-9]+"), "_")
        .trim('_')
        .ifBlank { "uncategorized" }
    return "custom_$slug"
}

private val cameraLookGroups = builtInCameraLookGroupDefinitions.map { group ->
    val labelResource = when (group.id) {
        "fujifilm" -> R.string.filter_category_fujifilm
        "color_film" -> R.string.filter_category_color_film
        "classic" -> R.string.filter_category_classic
        "bw" -> R.string.filter_category_black_white
        "leica" -> R.string.filter_category_leica
        "hasselblad" -> R.string.filter_category_hasselblad
        "zeiss" -> R.string.filter_category_zeiss
        "sony" -> R.string.filter_category_sony
        "cinema_log" -> R.string.filter_category_cinema_log
        else -> R.string.filter_category_basic
    }
    CameraLookGroup(group.id, labelResource, group.presets)
}

private fun cameraAeRangeCompatibleWithOneThirtiethExposure(camera: Camera): Range<Int>? {
    val advertised = runCatching {
        Camera2CameraInfo.from(camera.cameraInfo)
            .getCameraCharacteristic(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)
    }.getOrNull().orEmpty()
    // Only use FPS ranges actually advertised by this camera. A minimum of 30 FPS
    // constrains frame periods to 1/30 s or shorter while preserving AE/automatic ISO.
    return advertised
        .filter { it.lower >= 30 }
        .minWithOrNull(compareBy<Range<Int>>({ it.lower }, { it.upper - it.lower }, { it.upper }))
}

private fun applyCameraExposureState(
    camera: Camera,
    manualIsoEnabled: Boolean,
    manualShutterEnabled: Boolean,
    manualIso: Int,
    manualShutterNs: Long,
    liveIso: Int,
    liveShutterNs: Long
) {
    val state = resolveCameraExposureRequestState(
        manualIsoEnabled, manualShutterEnabled, manualIso, manualShutterNs, liveIso, liveShutterNs
    )
    val options = CaptureRequestOptions.Builder()
        .setCaptureRequestOption(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
        .setCaptureRequestOption(
            CaptureRequest.CONTROL_AE_MODE,
            if (state.automatic) CaptureRequest.CONTROL_AE_MODE_ON
            else CaptureRequest.CONTROL_AE_MODE_OFF
        )
    if (state.automatic) {
        cameraAeRangeCompatibleWithOneThirtiethExposure(camera)?.let { range ->
            options.setCaptureRequestOption(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, range)
        }
    }
    state.sensorSensitivityIso?.let {
        options.setCaptureRequestOption(CaptureRequest.SENSOR_SENSITIVITY, it)
    }
    state.sensorExposureTimeNs?.let {
        options.setCaptureRequestOption(CaptureRequest.SENSOR_EXPOSURE_TIME, it)
    }
    state.sensorFrameDurationNs?.let {
        options.setCaptureRequestOption(CaptureRequest.SENSOR_FRAME_DURATION, it)
    }
    Camera2CameraControl.from(camera.cameraControl).addCaptureRequestOptions(options.build())
    android.util.Log.d(
        "FUJI_EXPOSURE",
        "mode=${if (state.automatic) "AUTO" else "MANUAL"} " +
            "iso=${state.sensorSensitivityIso ?: "AE"} shutterNs=${state.sensorExposureTimeNs ?: "AE"}"
    )
}

/**
 * CameraX FocusMeteringAction retains the AF region; this applies the matching Camera2
 * AE lock explicitly after focus succeeds. Unsupported AE-lock devices are not reported
 * as having completed a full AF/AE lock.
 */
private fun applyCameraAfLock(camera: Camera, locked: Boolean): Boolean {
    val info = runCatching { Camera2CameraInfo.from(camera.cameraInfo) }.getOrNull() ?: return false
    val modes = runCatching { info.getCameraCharacteristic(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES) }.getOrNull() ?: return false
    if (modes.isEmpty()) return false
    val selectedMode = if (locked) {
        if (!modes.contains(CaptureRequest.CONTROL_AF_MODE_AUTO)) {
            android.util.Log.w("FUJI_AF", "AF lock unavailable: CONTROL_AF_MODE_AUTO not supported")
            return false
        }
        CaptureRequest.CONTROL_AF_MODE_AUTO
    } else {
        when {
            modes.contains(CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE) -> CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE
            modes.contains(CaptureRequest.CONTROL_AF_MODE_AUTO) -> CaptureRequest.CONTROL_AF_MODE_AUTO
            else -> return false
        }
    }
    val control = Camera2CameraControl.from(camera.cameraControl)
    return runCatching {
        val request = CaptureRequestOptions.Builder()
            .setCaptureRequestOption(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
            .setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, selectedMode)
            .setCaptureRequestOption(
                CaptureRequest.CONTROL_AF_TRIGGER,
                if (locked) CaptureRequest.CONTROL_AF_TRIGGER_START else CaptureRequest.CONTROL_AF_TRIGGER_CANCEL
            ).build()
        control.addCaptureRequestOptions(request)
        if (locked) {
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                runCatching {
                    control.addCaptureRequestOptions(
                        CaptureRequestOptions.Builder()
                            .setCaptureRequestOption(CaptureRequest.CONTROL_AF_TRIGGER, CaptureRequest.CONTROL_AF_TRIGGER_IDLE)
                            .build()
                    )
                }.onFailure { android.util.Log.w("FUJI_AF", "Could not settle AF-L trigger", it) }
            }, 450L)
        }
        android.util.Log.i("FUJI_AF", "AF_LOCK_ONLY state=$locked mode=$selectedMode")
        true
    }.onFailure { android.util.Log.w("FUJI_AF", "AF-L request failed", it) }.getOrDefault(false)
}

private fun applyCameraAwbLock(camera: Camera, locked: Boolean): Boolean {
    val cameraId = runCatching { CameraKit.cameraIdOf(camera) }
        .getOrNull() ?: "unknown"
    val available = runCatching {
        Camera2CameraInfo.from(camera.cameraInfo)
            .getCameraCharacteristic(CameraCharacteristics.CONTROL_AWB_LOCK_AVAILABLE) == true
    }.getOrDefault(false)
    if (!available) {
        android.util.Log.w("FUJI_AWB", "CONTROL_AWB_LOCK unavailable cameraId=$cameraId")
        return !locked
    }
    return runCatching {
        Camera2CameraControl.from(camera.cameraControl).addCaptureRequestOptions(
            CaptureRequestOptions.Builder()
                .setCaptureRequestOption(CaptureRequest.CONTROL_AWB_LOCK, locked)
                .build()
        )
        android.util.Log.i("FUJI_AWB", "CONTROL_AWB_LOCK=$locked applied cameraId=$cameraId")
        true
    }.onFailure {
        android.util.Log.w("FUJI_AWB", "Could not apply CONTROL_AWB_LOCK=$locked cameraId=$cameraId", it)
    }.getOrDefault(false)
}

private suspend fun applyCamera2OptionsAndAwait(
    camera: Camera,
    options: CaptureRequestOptions,
    operation: String
): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        Camera2CameraControl.from(camera.cameraControl)
            .addCaptureRequestOptions(options)
            .get(750L, TimeUnit.MILLISECONDS)
        true
    }.onFailure {
        android.util.Log.w("FUJI_CAMERA2_CONTROL", "$operation was not accepted by Camera2", it)
    }.getOrDefault(false)
}

private suspend fun applyCameraAeLockAndAwait(camera: Camera, locked: Boolean): Boolean {
    val cameraId = runCatching { CameraKit.cameraIdOf(camera) }
        .getOrNull() ?: "unknown"
    val available = runCatching {
        Camera2CameraInfo.from(camera.cameraInfo)
            .getCameraCharacteristic(CameraCharacteristics.CONTROL_AE_LOCK_AVAILABLE) == true
    }.getOrDefault(false)
    if (!available) {
        android.util.Log.w("FUJI_AF", "CONTROL_AE_LOCK unavailable cameraId=$cameraId")
        return !locked
    }
    val options = CaptureRequestOptions.Builder()
        .setCaptureRequestOption(CaptureRequest.CONTROL_AE_LOCK, locked)
        .build()
    val applied = applyCamera2OptionsAndAwait(camera, options, "CONTROL_AE_LOCK=$locked cameraId=$cameraId")
    android.util.Log.i("FUJI_AF", "CONTROL_AE_LOCK=$locked accepted=$applied cameraId=$cameraId")
    return applied
}

private suspend fun applyManualExposureAndAwait(
    camera: Camera,
    iso: Int,
    exposureNs: Long
): Boolean {
    val options = CaptureRequestOptions.Builder()
        .setCaptureRequestOption(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
        .setCaptureRequestOption(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF)
        .setCaptureRequestOption(CaptureRequest.SENSOR_SENSITIVITY, iso)
        .setCaptureRequestOption(CaptureRequest.SENSOR_EXPOSURE_TIME, clampCameraShutterExposureNs(exposureNs))
        .setCaptureRequestOption(CaptureRequest.SENSOR_FRAME_DURATION, maxOf(clampCameraShutterExposureNs(exposureNs), 10_000_000L))
        .build()
    return applyCamera2OptionsAndAwait(
        camera,
        options,
        "Manual exposure ISO=$iso exposureNs=$exposureNs"
    )
}

private fun applyCameraAeLock(camera: Camera, locked: Boolean): Boolean {
    val cameraId = runCatching { CameraKit.cameraIdOf(camera) }
        .getOrNull() ?: "unknown"
    val available = runCatching {
        Camera2CameraInfo.from(camera.cameraInfo)
            .getCameraCharacteristic(CameraCharacteristics.CONTROL_AE_LOCK_AVAILABLE) == true
    }.getOrDefault(false)

    if (!available) {
        android.util.Log.w("FUJI_AF", "CONTROL_AE_LOCK unavailable cameraId=$cameraId")
        return !locked
    }

    return runCatching {
        val options = CaptureRequestOptions.Builder()
            .setCaptureRequestOption(CaptureRequest.CONTROL_AE_LOCK, locked)
            .build()
        Camera2CameraControl.from(camera.cameraControl).addCaptureRequestOptions(options)
        android.util.Log.i("FUJI_AF", "CONTROL_AE_LOCK=$locked applied cameraId=$cameraId")
        true
    }.onFailure {
        android.util.Log.w("FUJI_AF", "Could not apply CONTROL_AE_LOCK=$locked cameraId=$cameraId", it)
    }.getOrDefault(false)
}


/**
 * Combined AF/AE lock based only on controls advertised by the active Camera2 device.
 * AF receives a one-shot trigger and is then retained in AUTO; AE is only claimed locked
 * when CONTROL_AE_LOCK_AVAILABLE is true.
 */
private fun applyCameraAfAeLock(camera: Camera, locked: Boolean): Boolean {
    val info = runCatching { Camera2CameraInfo.from(camera.cameraInfo) }.getOrNull()
        ?: return false
    val afModes = runCatching {
        info.getCameraCharacteristic(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES)
    }.getOrNull() ?: intArrayOf()
    if (afModes.isEmpty()) return false
    val aeAvailable = runCatching {
        info.getCameraCharacteristic(CameraCharacteristics.CONTROL_AE_LOCK_AVAILABLE) == true
    }.getOrDefault(false)
    val afMode = when {
        locked && afModes.contains(CaptureRequest.CONTROL_AF_MODE_AUTO) ->
            CaptureRequest.CONTROL_AF_MODE_AUTO
        afModes.contains(CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE) ->
            CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE
        afModes.contains(CaptureRequest.CONTROL_AF_MODE_AUTO) ->
            CaptureRequest.CONTROL_AF_MODE_AUTO
        else -> return false
    }
    return runCatching {
        val options = CaptureRequestOptions.Builder()
            .setCaptureRequestOption(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
            .setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, afMode)
            .setCaptureRequestOption(
                CaptureRequest.CONTROL_AF_TRIGGER,
                if (locked) CaptureRequest.CONTROL_AF_TRIGGER_START else CaptureRequest.CONTROL_AF_TRIGGER_CANCEL
            )
        if (aeAvailable) options.setCaptureRequestOption(CaptureRequest.CONTROL_AE_LOCK, locked)
        Camera2CameraControl.from(camera.cameraControl).addCaptureRequestOptions(options.build())
        if (locked) {
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                runCatching {
                    val settled = CaptureRequestOptions.Builder()
                        .setCaptureRequestOption(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
                        .setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, afMode)
                        .setCaptureRequestOption(CaptureRequest.CONTROL_AF_TRIGGER, CaptureRequest.CONTROL_AF_TRIGGER_IDLE)
                    if (aeAvailable) settled.setCaptureRequestOption(CaptureRequest.CONTROL_AE_LOCK, true)
                    Camera2CameraControl.from(camera.cameraControl).addCaptureRequestOptions(settled.build())
                }.onFailure { android.util.Log.w("FUJI_AF", "Could not retain AF/AE lock", it) }
            }, 450L)
        }
        android.util.Log.i("FUJI_AF", "AF/AE lock locked=$locked aeAvailable=$aeAvailable")
        !locked || aeAvailable
    }.onFailure { android.util.Log.w("FUJI_AF", "AF/AE lock request failed", it) }.getOrDefault(false)
}

private fun applyAutoExposure(camera: Camera) {
    val options = CaptureRequestOptions.Builder()
        .setCaptureRequestOption(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
        .setCaptureRequestOption(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
    cameraAeRangeCompatibleWithOneThirtiethExposure(camera)?.let { range ->
        options.setCaptureRequestOption(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, range)
    }
    val builtOptions = options.build()
    Camera2CameraControl.from(camera.cameraControl).addCaptureRequestOptions(builtOptions)
}

private fun applyManualExposure(camera: Camera, iso: Int, exposureNs: Long) {
    val options = CaptureRequestOptions.Builder()
        .setCaptureRequestOption(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
        .setCaptureRequestOption(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF)
        .setCaptureRequestOption(CaptureRequest.SENSOR_SENSITIVITY, iso)
        .setCaptureRequestOption(CaptureRequest.SENSOR_EXPOSURE_TIME, clampCameraShutterExposureNs(exposureNs))
        .setCaptureRequestOption(CaptureRequest.SENSOR_FRAME_DURATION, maxOf(clampCameraShutterExposureNs(exposureNs), 10_000_000L))
        .build()
    Camera2CameraControl.from(camera.cameraControl).addCaptureRequestOptions(options)
}

private fun applyManualFocus(camera: Camera, diopters: Float) {
    val options = CaptureRequestOptions.Builder()
        .setCaptureRequestOption(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
        .setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF)
        .setCaptureRequestOption(CaptureRequest.LENS_FOCUS_DISTANCE, diopters)
        .build()
    Camera2CameraControl.from(camera.cameraControl).addCaptureRequestOptions(options)
}

private fun applyAutoFocus(camera: Camera) {
    val options = CaptureRequestOptions.Builder()
        .setCaptureRequestOption(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
        .setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
        .build()
    Camera2CameraControl.from(camera.cameraControl).addCaptureRequestOptions(options)
}

/**
 * Issues a one-shot Camera2 AF trigger for devices that expose no AF metering regions.
 * CONTROL_AF_TRIGGER is reset to IDLE after the sensor has received the START edge.
 */
private fun triggerCamera2AfOnce(camera: Camera): Boolean = runCatching {
    val cameraId = runCatching {
        CameraKit.cameraIdOf(camera)
    }.getOrDefault("unknown")
    val control = Camera2CameraControl.from(camera.cameraControl)
    val start = CaptureRequestOptions.Builder()
        .setCaptureRequestOption(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
        .setCaptureRequestOption(
            CaptureRequest.CONTROL_AF_MODE,
            CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE
        )
        .setCaptureRequestOption(CaptureRequest.CONTROL_AF_TRIGGER, CaptureRequest.CONTROL_AF_TRIGGER_START)
        .build()
    control.addCaptureRequestOptions(start)
    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
        runCatching {
            val idle = CaptureRequestOptions.Builder()
                .setCaptureRequestOption(
                    CaptureRequest.CONTROL_AF_TRIGGER,
                    CaptureRequest.CONTROL_AF_TRIGGER_IDLE
                )
                .build()
            control.addCaptureRequestOptions(idle)
            android.util.Log.d("FUJI_AF", "CONTROL_AF_TRIGGER=IDLE cameraId=$cameraId")
        }.onFailure {
            android.util.Log.w("FUJI_AF", "Could not reset CONTROL_AF_TRIGGER cameraId=$cameraId", it)
        }
    }, 120L)
    android.util.Log.i("FUJI_AF", "CONTROL_AF_TRIGGER=START cameraId=$cameraId source=Camera2Fallback")
    true
}.onFailure {
    android.util.Log.w("FUJI_AF", "CONTROL_AF_TRIGGER_START failed", it)
}.getOrDefault(false)

private fun applyAutoWhiteBalance(camera: Camera) {
    val options = CaptureRequestOptions.Builder()
        .setCaptureRequestOption(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
        .setCaptureRequestOption(CaptureRequest.CONTROL_AWB_MODE, CaptureRequest.CONTROL_AWB_MODE_AUTO)
        .setCaptureRequestOption(CaptureRequest.CONTROL_AWB_LOCK, false)
        .setCaptureRequestOption(CaptureRequest.COLOR_CORRECTION_MODE, CaptureRequest.COLOR_CORRECTION_MODE_FAST)
        .build()
    Camera2CameraControl.from(camera.cameraControl).addCaptureRequestOptions(options)
}

private fun applyManualWhiteBalance(camera: Camera, kelvin: Int) {
    // Approximate correlated color temperature with Camera2 sensor color-correction gains.
    val warmth = ((6500f - kelvin.coerceIn(2500, 8000)) / 4000f).coerceIn(-0.85f, 1f)
    val redGain = (1f + warmth * 0.42f).coerceIn(0.65f, 2.0f)
    val blueGain = (1f - warmth * 0.38f).coerceIn(0.65f, 2.0f)
    val gains = RggbChannelVector(redGain, 1f, 1f, blueGain)
    val options = CaptureRequestOptions.Builder()
        .setCaptureRequestOption(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
        .setCaptureRequestOption(CaptureRequest.CONTROL_AWB_MODE, CaptureRequest.CONTROL_AWB_MODE_OFF)
        .setCaptureRequestOption(CaptureRequest.COLOR_CORRECTION_MODE, CaptureRequest.COLOR_CORRECTION_MODE_TRANSFORM_MATRIX)
        .setCaptureRequestOption(CaptureRequest.COLOR_CORRECTION_GAINS, gains)
        .build()
    Camera2CameraControl.from(camera.cameraControl).addCaptureRequestOptions(options)
}

private fun shutterTimeLabel(value: Long): String {
    if (value <= 0L) return "--"
    val seconds = value / 1_000_000_000.0
    return if (seconds >= 0.5) {
        String.format(Locale.US, "%.1f″", seconds)
    } else {
        "1/" + (1.0 / seconds).roundToInt()
    }
}

private fun shutterFraction(value: Long, minValue: Long, maxValue: Long): Float {
    if (minValue <= 0L || maxValue <= minValue) return 0.5f
    val minLog = kotlin.math.ln(minValue.toDouble())
    val maxLog = kotlin.math.ln(maxValue.toDouble())
    return ((kotlin.math.ln(value.coerceIn(minValue, maxValue).toDouble()) - minLog) /
        (maxLog - minLog)).toFloat().coerceIn(0f, 1f)
}

private fun shutterFromFraction(value: Float, minValue: Long, maxValue: Long): Long {
    if (minValue <= 0L || maxValue <= minValue) return 10_000_000L
    val minLog = kotlin.math.ln(minValue.toDouble())
    val maxLog = kotlin.math.ln(maxValue.toDouble())
    return kotlin.math.exp(minLog + (maxLog - minLog) * value).toLong().coerceIn(minValue, maxValue)
}

@Composable
private fun cameraSliderColors() = SliderDefaults.colors(
    thumbColor = FujiSkin.orange,
    activeTrackColor = FujiSkin.orange,
    inactiveTrackColor = Color(0xFF3A3A3A)
)

@Composable
private fun MiniChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(Modifier.clip(RoundedCornerShape(7.dp))
        .background(if (selected) FujiSkin.orange else CamColors.Chip)
        .animaTClickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 7.dp)) {
        Text(label, color = if (selected) Color.Black else Color.White,
            fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun Histogram(bins: IntArray, modifier: Modifier = Modifier) {
    Canvas(modifier.background(Color(0x66000000), RoundedCornerShape(6.dp))) {
        val maxValue = (bins.maxOrNull() ?: 1).coerceAtLeast(1)
        val barWidth = size.width / bins.size
        bins.forEachIndexed { index, value ->
            val height = size.height * value / maxValue
            drawRect(Color(0xCCFFFFFF), Offset(index * barWidth, size.height - height),
                DrawSize(barWidth, height))
        }
    }
}

@Composable
private fun RgbHistogram(
    red: IntArray,
    green: IntArray,
    blue: IntArray,
    modifier: Modifier = Modifier
) {
    Canvas(modifier.background(Color(0x77000000), RoundedCornerShape(6.dp))) {
        val maxValue = maxOf(
            red.maxOrNull() ?: 0,
            green.maxOrNull() ?: 0,
            blue.maxOrNull() ?: 0,
            1
        ).toFloat()
        val stroke = 1.25.dp.toPx()
        fun drawSeries(values: IntArray, color: Color) {
            if (values.size < 2) return
            for (index in 0 until values.lastIndex) {
                val x1 = size.width * index / (values.size - 1f)
                val x2 = size.width * (index + 1) / (values.size - 1f)
                val y1 = size.height * (1f - values[index] / maxValue)
                val y2 = size.height * (1f - values[index + 1] / maxValue)
                drawLine(color, Offset(x1, y1), Offset(x2, y2), strokeWidth = stroke)
            }
        }
        drawSeries(red, Color(0xFFFF5252))
        drawSeries(green, Color(0xFF69F0AE))
        drawSeries(blue, Color(0xFF448AFF))
    }
}


// These animation layers read Animatable state from the draw/layer phase. They deliberately
// avoid reading per-frame values in CameraScreen, where such reads would recompose the
// entire camera control tree for a small preview-only effect.
@Composable
private fun CameraShutterCurtain(
    progress: androidx.compose.runtime.State<Float>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier) {
        val amount = progress.value.coerceIn(0f, 1f)
        if (amount > 0f) {
            // A restrained top-edge gleam acknowledges the shutter without ever obscuring
            // the live image or creating the black → preview → black sequence on capture.
            drawLine(
                color = Color.White.copy(alpha = 0.20f * amount),
                start = Offset(0f, 1.2.dp.toPx()),
                end = Offset(size.width, 1.2.dp.toPx()),
                strokeWidth = 1.2.dp.toPx()
            )
        }
    }
}

@Composable
private fun CameraPreviewProcessingOverlay(
    modifier: Modifier,
    mode: String,
    idleNovaEffect: Boolean,
    progressPercent: Int,
    reducedMotion: Boolean,
    simpleMode: Boolean,
    holdSteady: Boolean,
    activationProgress: androidx.compose.runtime.State<Float>,
    freezeAlpha: androidx.compose.runtime.State<Float>,
    effectPosition: androidx.compose.runtime.State<Float>,
    freezeVisible: Boolean,
    completionBloom: Boolean,
    density: Float,
    interactionSource: MutableInteractionSource
) {
    Box(modifier) {
        Canvas(
            Modifier.fillMaxSize().graphicsLayer {
                alpha = if (freezeVisible) freezeAlpha.value else 0.35f
            }
        ) {
            val activation = activationProgress.value
            val position = effectPosition.value
            val passSeconds = if (mode == "night") 6.5f else 8.5f
            val timeSeconds = if (idleNovaEffect) {
                activation * 6.6667f
            } else {
                ((position + 0.35f) / 1.70f).coerceIn(0f, 1f) * passSeconds
            }
            CameraPreviewProcessingEffect.draw(
                canvas = drawContext.canvas.nativeCanvas,
                width = size.width,
                height = size.height,
                mode = mode,
                timeSeconds = timeSeconds,
                progressPercent = if (idleNovaEffect) 0 else progressPercent,
                reducedMotion = reducedMotion,
                simpleMode = simpleMode,
                holdSteady = holdSteady,
                idleNovaBorder = idleNovaEffect,
                activationProgress = activation,
                completionBloom = completionBloom,
                density = density
            )
        }
        if (freezeVisible) {
            Box(
                Modifier.fillMaxSize().clickable(
                    interactionSource = interactionSource,
                    indication = null
                ) {}
            )
        }
    }
}
