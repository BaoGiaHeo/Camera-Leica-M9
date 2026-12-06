package com.example.camui

import android.content.ActivityNotFoundException
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.os.StrictMode
import android.provider.MediaStore
import android.view.OrientationEventListener
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {
    private var frameMetricsDiagnostics: CameraFrameMetricsDiagnostics? = null
    private var latestThermalStatusForDisplay: Int = PowerManager.THERMAL_STATUS_NONE

    override fun onDestroy() {
        frameMetricsDiagnostics?.close()
        frameMetricsDiagnostics = null
        super.onDestroy()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        AppLanguageManager.refreshSystemLanguage(this)
        android.util.Log.i("FUJI_SCREEN_PROFILE", ScreenProfile.read(this).diagnosticLine())
        hideStatusBar()
    }


    /**
     * Existing installs are upgraded in place and must bypass the introduction.
     * A genuinely new package install shows it once; the completion flag then
     * lives in the app's private settings alongside the camera preferences.
     */
    private fun shouldShowFirstActivation(preferences: android.content.SharedPreferences): Boolean {
        if (preferences.contains("first_activation_completed")) {
            return !preferences.getBoolean("first_activation_completed", false)
        }
        val isFreshInstall = runCatching {
            val info = packageManager.getPackageInfo(packageName, 0)
            info.firstInstallTime >= info.lastUpdateTime - 5_000L
        }.getOrDefault(false)
        if (!isFreshInstall) {
            preferences.edit().putBoolean("first_activation_completed", true).apply()
            return false
        }
        return true
    }

    private fun mostRecentPhotoUri(): Uri? {
        val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(MediaStore.Images.Media._ID)
        val selection = "${MediaStore.Images.Media.RELATIVE_PATH} LIKE ? AND ${MediaStore.Images.Media.MIME_TYPE} = ?"
        val selectionArgs = arrayOf("Pictures/FujifilmMode/%", "image/jpeg")
        val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"
        return runCatching {
            contentResolver.query(collection, projection, selection, selectionArgs, sortOrder)?.use { cursor ->
                if (!cursor.moveToFirst()) null else {
                    val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID))
                    ContentUris.withAppendedId(collection, id)
                }
            }
        }.getOrNull()
    }

    /**
     * Open one concrete image in the device photo viewer. CATEGORY_APP_GALLERY launches
     * the gallery home/feed, which is not the requested photo-view destination.
     */
    private fun openDeviceGallery(latestPhoto: Uri?): Boolean {
        val photoUri = latestPhoto ?: mostRecentPhotoUri()
        if (photoUri != null) {
            CrashContextDiagnostics.recordUiEvent("ALBUM_OPEN source=native-gallery image=latest")
            val imageIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(photoUri, "image/jpeg")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                startActivity(imageIntent)
                return true
            } catch (_: ActivityNotFoundException) {
            } catch (_: SecurityException) {
            }
        }

        // With no photo, open the device's Gallery application rather than an in-app album.
        CrashContextDiagnostics.recordUiEvent("ALBUM_OPEN source=native-gallery image=none")
        val galleryIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_APP_GALLERY)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            startActivity(galleryIntent)
            return true
        } catch (_: ActivityNotFoundException) {
        } catch (_: SecurityException) {
        }

        // Some devices expose the gallery only through the media picker contract.
        val pickerIntent = Intent(Intent.ACTION_PICK).apply {
            setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            startActivity(pickerIntent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }

    /** Apply a thermal-aware display cadence without changing CameraX's 30 FPS preview target. */
    private fun updateThermalStatusForDisplay(status: Int) {
        latestThermalStatusForDisplay = status
        applyThermalAwareRefreshRate(status)
    }

    @Suppress("DEPRECATION")
    private fun applyThermalAwareRefreshRate(thermalStatus: Int) {
        runCatching {
            val activeDisplay = windowManager.defaultDisplay
            val currentMode = activeDisplay.mode
            val supportedModes = activeDisplay.supportedModes.filter {
                it.physicalWidth == currentMode.physicalWidth &&
                    it.physicalHeight == currentMode.physicalHeight
            }
            if (supportedModes.isEmpty()) return

            val thermallyConstrained = isThermallyConstrained(thermalStatus)
            val selectedRefreshRate = selectThermalRefreshRate(
                supportedModes.map { it.refreshRate },
                thermalStatus
            ) ?: return
            val selectedMode = supportedModes.firstOrNull {
                it.refreshRate == selectedRefreshRate
            } ?: return

            val params = window.attributes
            params.preferredDisplayModeId = selectedMode.modeId
            params.preferredRefreshRate = selectedMode.refreshRate
            window.attributes = params
            if (Build.VERSION.SDK_INT >= 35) {
                window.decorView.setRequestedFrameRate(
                    if (thermallyConstrained) {
                        android.view.View.REQUESTED_FRAME_RATE_CATEGORY_NORMAL
                    } else {
                        android.view.View.REQUESTED_FRAME_RATE_CATEGORY_HIGH
                    }
                )
            }
            getSharedPreferences("fujifilm_settings", MODE_PRIVATE).edit()
                .putFloat("preferred_refresh_rate", selectedMode.refreshRate)
                .apply()
            android.util.Log.i(
                "FUJI_DISPLAY",
                "Thermal policy status=$thermalStatus constrained=$thermallyConstrained " +
                    "requested=${selectedMode.refreshRate}Hz at ${selectedMode.physicalWidth}x${selectedMode.physicalHeight}"
            )
        }.onFailure {
            android.util.Log.w(
                "FUJI_DISPLAY",
                "Could not apply thermal-aware display mode; using system default",
                it
            )
        }
    }

    private fun hideStatusBar() {
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    override fun onResume() {
        super.onResume()
        hideStatusBar()
        applyThermalAwareRefreshRate(latestThermalStatusForDisplay)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideStatusBar()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (BuildConfig.DEBUG) {
            // Catch disk/network work and leaked framework objects during camera-screen iteration.
            // penaltyLog keeps this diagnostic-only; it never crashes the capture flow.
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder().detectAll().penaltyLog().build()
            )
            StrictMode.setVmPolicy(
                StrictMode.VmPolicy.Builder().detectAll().penaltyLog().build()
            )
            frameMetricsDiagnostics = CameraFrameMetricsDiagnostics.attach(window)
        }
        // This migration synchronously commits across several preference files.
        // Keep slow storage/emulator I/O off the activity thread so the first camera frame can draw.
        Thread({
            runCatching {
                android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND)
            }
            LegacyColorAdjustmentCleanup.migrateOnce(applicationContext)
        }, "fuji-legacy-color-cleanup").apply {
            isDaemon = true
            start()
        }
        val builtInFilterCount = builtInCameraLookPresetDefinitions.size
        val expectedBuiltInFilterCount = 95
        val builtInFilterCatalogValid = builtInCameraLookCatalogIsValid() &&
            builtInFilterCount == expectedBuiltInFilterCount
        android.util.Log.i(
            "FUJI_FILTER",
            "BUILT_IN_FILTER_CATALOG count=$builtInFilterCount expected=$expectedBuiltInFilterCount valid=$builtInFilterCatalogValid"
        )
        CrashContextDiagnostics.recordUiEvent(
            "BUILT_IN_FILTER_CATALOG count=$builtInFilterCount expected=$expectedBuiltInFilterCount valid=$builtInFilterCatalogValid"
        )
        if (!builtInFilterCatalogValid) {
            android.util.Log.e("FUJI_FILTER", "Built-in film catalog failed the 95-entry integrity check")
        }
        // Built-in LUTs are loaded lazily when a filter is selected. Parsing all 95
        // presets on every Activity start competed with CameraX startup for CPU, I/O
        // and heap; the cache only retains eight entries, so most of that work was
        // immediately evicted. Asset/catalog integrity belongs in CI tests, not startup.
        CrashContextDiagnostics.recordUiEvent(
            "BUILT_IN_LUT_LOADING=lazy count=$builtInFilterCount"
        )
        android.util.Log.i("FUJI_SCREEN_PROFILE", ScreenProfile.read(this).diagnosticLine())
        val settingsPrefs = getSharedPreferences("fujifilm_settings", MODE_PRIVATE)
        // Migrate all retired LunaDream IDs to the one supported Nova 1 mode.
        // The legacy key is removed after this one-time value conversion.
        val storedNovaMode = settingsPrefs.getString("lunanova_mode", null)
        val legacyDreamMode = settingsPrefs.getString("lunadream_mode", null)
        settingsPrefs.edit()
            .putString(
                "lunanova_mode",
                LunaNovaCapturePolicy.normalizeMode(storedNovaMode ?: legacyDreamMode)
            )
            .remove("lunadream_mode")
            .apply()
        // RawDream depended on the removed processor. Preserve RAW/DNG as a simple sensor mode.
        if (settingsPrefs.getString("raw_capture_mode", "jpeg") in setOf("raw_plus", "raw_dream")) {
            settingsPrefs.edit().putString("raw_capture_mode", "raw").apply()
        }
        // 3.2.0 resets accidental legacy mode migration before Compose reads camera state.
        if (!settingsPrefs.getBoolean("fuji_320_defaults_migrated", false)) {
            settingsPrefs.edit()
                .remove("hdmp_render_profile")
                .remove("hdmp_output_mp")
                .putBoolean("watermark_enabled", false)
                .putString("selected_filter", "None")
                .putBoolean("fuji_320_defaults_migrated", true)
                .putBoolean("fuji_320_preview_filter_selftest_pending", true)
                .apply()
            android.util.Log.i("FUJI_320_MIGRATION", "NOVA_PREF_MIGRATION=complete WATERMARK=off FILTER=None")
        } else {
            if (!settingsPrefs.contains("watermark_enabled")) {
                settingsPrefs.edit().putBoolean("watermark_enabled", false).apply()
            }
        }
        settingsPrefs.edit().putBoolean("first_activation_completed", true).apply()
        AppLanguageManager.setLanguage(this, "vi")
        // Allow portrait, landscape and both reverse orientations; configChanges keeps Activity/camera alive.
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        window.attributes = window.attributes.apply {
            rotationAnimation = WindowManager.LayoutParams.ROTATION_ANIMATION_SEAMLESS
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            }
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        hideStatusBar()
        applyThermalAwareRefreshRate(latestThermalStatusForDisplay)
        setContent {
            // Explicitly expose the hosting Activity's registry to every nested ComposeView.
            // This prevents rememberLauncherForActivityResult from seeing a null owner when
            // the camera screen is hosted through an embedded ComposeView composition.
            CompositionLocalProvider(
                LocalActivityResultRegistryOwner provides this@MainActivity
            ) {
            CamTheme {
                var bootSplashVisible by remember { mutableStateOf(true) }
                val bootSplashAlpha = remember { Animatable(1f) }
                LaunchedEffect(Unit) {
                    // The full licensed pack is bundled in the APK. Install it once on first launch
                    // off the main thread, before the splash disappears, so filters and watermarks
                    // are ready without a manual ZIP import step.
                    val bundledAssetInstall = withContext(Dispatchers.IO) {
                        runCatching {
                            ensureBundledLicensedCameraAssetPackInstalled(this@MainActivity)
                        }
                    }
                    bundledAssetInstall.onSuccess { result ->
                        if (result != null) {
                            android.util.Log.i(
                                "FUJI_ASSET_BOOTSTRAP",
                                "FIRST_LAUNCH_INSTALL_COMPLETE pngLuts=${result.importedPngLuts} " +
                                    "watermarks=${result.watermarkTemplateCount}"
                            )
                        }
                    }.onFailure { failure ->
                        android.util.Log.e(
                            "FUJI_ASSET_BOOTSTRAP",
                            "FIRST_LAUNCH_INSTALL_FAILED; camera will start without publishing partial assets",
                            failure
                        )
                        android.widget.Toast.makeText(
                            this@MainActivity,
                            "Không thể cài gói tài nguyên camera: ${failure.message ?: "lỗi không xác định"}",
                            android.widget.Toast.LENGTH_LONG
                        ).show()
                    }

                    // Keep the camera/preview bound while an optional user-selected boot sound plays.
                    // Reuse the preferences instance opened by onCreate before Compose starts.
                    val bootUri = settingsPrefs.getString("boot_sound_uri", null)
                    android.util.Log.i(
                        "FUJI_BOOT_SPLASH",
                        "SPLASH_START soundSelected=${!bootUri.isNullOrBlank()}"
                    )
                    if (bootUri.isNullOrBlank()) {
                        delay(1_000L)
                    } else {
                        // A broken document provider must not leave the boot screen covering
                        // the camera indefinitely if MediaPlayer never reports prepare/error.
                        val played = kotlinx.coroutines.withTimeoutOrNull(6_000L) {
                            BootSoundEngine.play(this@MainActivity, bootUri)
                        }
                        if (played == null) {
                            android.util.Log.w("FUJI_BOOT_SPLASH", "Boot audio preparation timed out; releasing player")
                        } else if (!played) {
                            delay(1_000L)
                        }
                    }
                    bootSplashAlpha.animateTo(0f, tween(160, easing = FastOutSlowInEasing))
                    bootSplashVisible = false
                    android.util.Log.i("FUJI_BOOT_SPLASH", "SPLASH_HIDDEN")
                }
                var page by remember { mutableStateOf("camera") }
                val pageTransitionScope = rememberCoroutineScope()
                var pageCurtainMessage by remember { mutableStateOf("") }
                val pageCurtainAlpha = remember { Animatable(0f) }
                var pageCurtainJob by remember { mutableStateOf<Job?>(null) }
                fun openPageThroughCurtain(targetPage: String, message: String) {
                    pageCurtainJob?.cancel()
                    pageCurtainJob = pageTransitionScope.launch {
                        pageCurtainMessage = message
                        pageCurtainAlpha.snapTo(0f)
                        pageCurtainAlpha.animateTo(1f, tween(250, easing = FastOutSlowInEasing))
                        page = targetPage
                        // Keep the black screen visible at least 600 ms after the target page is requested.
                        delay(600L)
                        pageCurtainAlpha.animateTo(0f, tween(250, easing = FastOutSlowInEasing))
                        pageCurtainMessage = ""
                        pageCurtainJob = null
                    }
                }
                // Keep CameraScreen and its PreviewView alive; settings pages are a separate overlay.
                var overlayPage by remember { mutableStateOf("settings") }
                var overlayVisible by remember { mutableStateOf(false) }
                val overlayAlpha = remember { Animatable(0f) }
                val overlayScale = remember { Animatable(0.985f) }
                val overlayOffsetY = remember { Animatable(0f) }
                val overlayOffsetX = remember { Animatable(0f) }
                val overlayDimAlpha = remember { Animatable(0f) }
                val density = LocalDensity.current
                val overlayEnterOffsetY = with(density) { 8.dp.toPx() }
                val overlayTabOffsetX = with(density) { 12.dp.toPx() }

                var settingsSubpageReturnTarget by remember { mutableStateOf("camera") }
                var manualAnimationPerformanceMode by remember {
                    mutableStateOf(settingsPrefs.getBoolean("animation_performance_mode_enabled", false))
                }
                var thermalStatus by remember { mutableIntStateOf(PowerManager.THERMAL_STATUS_NONE) }
                DisposableEffect(Unit) {
                    val powerManager = this@MainActivity.getSystemService(Context.POWER_SERVICE) as? PowerManager
                    val listener = PowerManager.OnThermalStatusChangedListener { status ->
                        thermalStatus = status
                        this@MainActivity.updateThermalStatusForDisplay(status)
                    }
                    thermalStatus = runCatching {
                        powerManager?.currentThermalStatus ?: PowerManager.THERMAL_STATUS_NONE
                    }.getOrDefault(PowerManager.THERMAL_STATUS_NONE)
                    this@MainActivity.updateThermalStatusForDisplay(thermalStatus)
                    runCatching { powerManager?.addThermalStatusListener(listener) }
                    onDispose { runCatching { powerManager?.removeThermalStatusListener(listener) } }
                }
                val animationPerformanceMode = manualAnimationPerformanceMode ||
                    thermalStatus >= PowerManager.THERMAL_STATUS_MODERATE
                val reducedMotion = remember {
                    AnimaT.isSystemReducedMotion(this@MainActivity)
                }
                LaunchedEffect(page, animationPerformanceMode, reducedMotion) {
                    if (page == "camera") {
                        if (overlayVisible) {
                            val duration = if (reducedMotion) 0 else if (animationPerformanceMode) 70 else Tuning.SETTINGS_EXIT_MS
                            coroutineScope {
                                launch { overlayAlpha.animateTo(0f, tween(duration, easing = FastOutSlowInEasing)) }
                                launch { overlayScale.animateTo(0.995f, tween(duration, easing = FastOutSlowInEasing)) }
                                launch { overlayOffsetY.animateTo(overlayEnterOffsetY, tween(duration, easing = FastOutSlowInEasing)) }
                                launch { overlayDimAlpha.animateTo(0f, tween(duration, easing = FastOutSlowInEasing)) }
                            }
                            overlayVisible = false
                        }
                    } else if (!overlayVisible) {
                        overlayPage = page
                        overlayVisible = true
                        overlayAlpha.snapTo(0f)
                        overlayScale.snapTo(0.985f)
                        overlayOffsetY.snapTo(overlayEnterOffsetY)
                        overlayOffsetX.snapTo(0f)
                        overlayDimAlpha.snapTo(0f)
                        val duration = if (reducedMotion) 0 else if (animationPerformanceMode) 90 else Tuning.SETTINGS_ENTER_MS
                        coroutineScope {
                            launch { overlayAlpha.animateTo(1f, tween(duration, easing = FastOutSlowInEasing)) }
                            launch { overlayScale.animateTo(1f, tween(duration, easing = FastOutSlowInEasing)) }
                            launch { overlayOffsetY.animateTo(0f, tween(duration, easing = FastOutSlowInEasing)) }
                            launch { overlayDimAlpha.animateTo(0.85f, tween(duration, easing = FastOutSlowInEasing)) }
                        }
                    } else if (overlayPage != page) {
                        val exitDuration = if (reducedMotion) 0 else if (animationPerformanceMode) 70 else 100
                        overlayAlpha.animateTo(0f, tween(exitDuration, easing = FastOutSlowInEasing))
                        overlayPage = page
                        overlayOffsetX.snapTo(overlayTabOffsetX)
                        val enterDuration = if (reducedMotion) 0 else if (animationPerformanceMode) 90 else Tuning.SETTINGS_TAB_MS
                        coroutineScope {
                            launch { overlayAlpha.animateTo(1f, tween(enterDuration, easing = FastOutSlowInEasing)) }
                            launch { overlayOffsetX.animateTo(0f, tween(enterDuration, easing = FastOutSlowInEasing)) }
                        }
                    }
                    CrashContextDiagnostics.updateRoute(page)
                }
                var showGrid by remember { mutableStateOf(settingsPrefs.getBoolean("viewfinder_grid_enabled", true)) }
                var showHist by remember { mutableStateOf(settingsPrefs.getBoolean("viewfinder_histogram_enabled", true)) }
                var focusPeaking by remember { mutableStateOf(settingsPrefs.getBoolean("viewfinder_focus_peaking_enabled", false)) }
                var ratioIdx by remember {
                    mutableIntStateOf(
                        settingsPrefs.getInt("capture_ratio_index", 1)
                            .coerceIn(0, aspectRatios.lastIndex)
                    )
                }

                BackHandler(enabled = page != "camera" && page != "activation") {
                    page = when (page) {
                        "toolbox", "contents", "watermark_panel", "camera_ids" -> settingsSubpageReturnTarget
                        else -> "camera"
                    }
                }
                Box(Modifier.fillMaxSize()) {
                    // Keep the camera composition and its CaptureSession alive beneath
                    // Settings, Toolbox and Contents. Closing these panels therefore does
                    // not dispose/rebind PreviewView or create a black preview interval.
                    if (page != "activation") {
                    CameraScreen(
                        onOpenSettings = { page = "settings" },
                        onOpenToolbox = { settingsSubpageReturnTarget = "camera"; page = "toolbox" },
                        onOpenContentManagement = { settingsSubpageReturnTarget = "camera"; page = "contents" },
                        onOpenAlbum = { latestPhoto ->
                            if (!openDeviceGallery(latestPhoto)) {
                                android.widget.Toast.makeText(
                                    this@MainActivity,
                                    getString(R.string.gallery_app_unavailable),
                                    android.widget.Toast.LENGTH_LONG
                                ).show()
                            }
                        },
                        showGrid = showGrid,
                        onShowGrid = { showGrid = it; settingsPrefs.edit().putBoolean("viewfinder_grid_enabled", it).apply() },
                        showHist = showHist,
                        onShowHist = { showHist = it; settingsPrefs.edit().putBoolean("viewfinder_histogram_enabled", it).apply() },
                        focusPeaking = focusPeaking,
                        onFocusPeaking = { focusPeaking = it; settingsPrefs.edit().putBoolean("viewfinder_focus_peaking_enabled", it).apply() },
                        ratioIdx = ratioIdx,
                        onRatio = { nextIndex ->
                            ratioIdx = nextIndex.coerceIn(0, aspectRatios.lastIndex)
                            settingsPrefs.edit()
                                .putInt("capture_ratio_index", ratioIdx)
                                .putBoolean("capture_ratio_index_v20202", true)
                                .putBoolean("capture_ratio_index_v20203", true)
                                .apply()
                        },
                        performanceMode = animationPerformanceMode,
                        thermalStatus = thermalStatus,
                        onOpenWatermarkPanel = { settingsSubpageReturnTarget = "camera"; page = "watermark_panel" },
                        cameraScreenVisible = page == "camera"
                    )
                    }
                    if (overlayVisible) {
                        // The dim layer is independent from the panel; it never crossfades a full-screen camera.
                        Box(
                            Modifier.fillMaxSize()
                                .graphicsLayer { alpha = overlayDimAlpha.value }
                                .background(ComposeColor.Black)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { /* Consume taps outside the panel; never pass them to the camera preview. */ }
                        )
                    }
                    // Keep the last Settings composition alive while hidden. The first Settings
                    // open is an alpha/scale/translation animation rather than a cold menu build.
                    // Translate a hidden layer outside the LCD so it cannot intercept camera taps.
                    Box(
                        Modifier.fillMaxSize().graphicsLayer {
                            alpha = overlayAlpha.value
                            scaleX = overlayScale.value
                            scaleY = overlayScale.value
                            translationY = overlayOffsetY.value
                            translationX = if (overlayVisible) overlayOffsetX.value else size.width * 2f
                        }
                    ) {
                            when (overlayPage) {
                                "activation" -> ActivationScreen(
                                    onComplete = {
                                        settingsPrefs.edit().putBoolean("first_activation_completed", true).apply()
                                        page = "camera"
                                    }
                                )
                                "settings" -> androidx.compose.foundation.layout.BoxWithConstraints(
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    // Landscape LCD bounds from the supplied 924×427 reference:
                                    // x=6–57%, y=16–92.5%. Keep the live camera rendered behind it.
                                    val settingsPanelModifier = Modifier.fillMaxSize()
                                    SettingsScreen(
                                        onBack = { page = "camera" },
                                        onOpenToolbox = { settingsSubpageReturnTarget = "settings"; page = "toolbox" },
                                        onOpenContentsManagement = { settingsSubpageReturnTarget = "settings"; page = "contents" },
                                        ratioIdx = ratioIdx,
                                        onRatio = { nextIndex ->
                                            ratioIdx = nextIndex.coerceIn(0, aspectRatios.lastIndex)
                                            settingsPrefs.edit()
                                                .putInt("capture_ratio_index", ratioIdx)
                                                .putBoolean("capture_ratio_index_v20202", true)
                                                .putBoolean("capture_ratio_index_v20203", true)
                                                .apply()
                                        },
                                        showGrid = showGrid,
                                        onShowGrid = { showGrid = it; settingsPrefs.edit().putBoolean("viewfinder_grid_enabled", it).apply() },
                                        showHist = showHist,
                                        onShowHist = { showHist = it; settingsPrefs.edit().putBoolean("viewfinder_histogram_enabled", it).apply() },
                                        focusPeaking = focusPeaking,
                                        onFocusPeaking = { focusPeaking = it; settingsPrefs.edit().putBoolean("viewfinder_focus_peaking_enabled", it).apply() },
                                        onReplayActivation = { },
                                        onOpenWatermarkPanel = {
                                            settingsSubpageReturnTarget = "settings"
                                            page = "watermark_panel"
                                        },
                                        onOpenCameraIds = {
                                            settingsSubpageReturnTarget = "settings"
                                            page = "camera_ids"
                                        },
                                        performanceMode = animationPerformanceMode,
                                        modifier = settingsPanelModifier
                                    )
                                }
                                "toolbox" -> ToolboxScreen(
                                    onBack = { page = settingsSubpageReturnTarget },
                                    showGrid = showGrid,
                                    onShowGrid = { showGrid = it; settingsPrefs.edit().putBoolean("viewfinder_grid_enabled", it).apply() },
                                    showHist = showHist,
                                    onShowHist = { showHist = it; settingsPrefs.edit().putBoolean("viewfinder_histogram_enabled", it).apply() },
                                    focusPeaking = focusPeaking,
                                    onFocusPeaking = { focusPeaking = it; settingsPrefs.edit().putBoolean("viewfinder_focus_peaking_enabled", it).apply() },
                                    animationPerformanceMode = manualAnimationPerformanceMode,
                                    onAnimationPerformanceModeChanged = {
                                        manualAnimationPerformanceMode = it
                                        settingsPrefs.edit().putBoolean("animation_performance_mode_enabled", it).apply()
                                    },
                                )
                                "watermark_panel" -> WatermarkPanelScreen(onBack = { page = settingsSubpageReturnTarget })
                                "camera_ids" -> CameraIdsScreen(onBack = { page = settingsSubpageReturnTarget })
                                "contents" -> ContentManagementScreen(onBack = { page = settingsSubpageReturnTarget })
                                else -> Spacer(Modifier.fillMaxSize())
                            }
                    }
                    if (bootSplashVisible) {
                        Box(Modifier.fillMaxSize().graphicsLayer { alpha = bootSplashAlpha.value }) {
                            FujifilmBootSplash()
                        }
                    }
                    if (pageCurtainMessage.isNotEmpty()) {
                        Box(
                            Modifier.fillMaxSize()
                                .graphicsLayer { alpha = pageCurtainAlpha.value }
                                .background(ComposeColor.Black)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                pageCurtainMessage,
                                color = ComposeColor.White,
                                fontSize = 13.sp,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                        }
                    }
                }
            }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun FujifilmBootSplash() {
    Box(
        Modifier.fillMaxSize().background(ComposeColor.White),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.fujifilm_wordmark),
            contentDescription = "FUJIFILM — màn khởi động",
            modifier = Modifier.fillMaxWidth(0.29f).height(60.dp),
            contentScale = ContentScale.Fit
        )
    }
}
