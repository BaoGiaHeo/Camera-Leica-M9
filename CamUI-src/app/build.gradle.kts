import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Base64
import java.io.ByteArrayOutputStream
import java.io.ByteArrayInputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

androidComponents {
    // The 2.9.2 package publishes a single Debug variant; do not create a Release APK.
    beforeVariants(selector().withBuildType("release")) { variantBuilder ->
        variantBuilder.enable = false
    }
}

android {
    namespace = "com.example.camui"
    compileSdk = 37
    ndkVersion = "27.2.12479018"
    defaultConfig {
        applicationId = "com.fujiflim.mode"
        minSdk = 29
        // Keep targetSdk unchanged to avoid changing runtime permission behavior.
        targetSdk = 37
        versionCode = 42
        versionName = "5.6.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        externalNativeBuild {
            cmake {
                cppFlags += listOf("-std=c++17")
            }
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    // 2.9.2 intentionally publishes one installable Debug APK only.
    // No developer/release variants, signing overrides, or minification are required.
    buildTypes {
        debug {
            buildConfigField("boolean", "DEVELOPER_LOG_ENABLED", "false")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    androidResources {
        // The nested built-in LUT ZIP is already compressed; store it unchanged in APK assets.
        noCompress += listOf("mp3", "zip")
    }

    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
    }
}


val kk7FontSource = layout.projectDirectory.file("src/main/assets/fonts/vcr_osd_mono_kk7.ttf.gz")
val kk7FontResourceDirectory = layout.projectDirectory.dir("src/main/res/font")
val kk7FontResource = kk7FontResourceDirectory.file("vcr_osd_mono_kk7.ttf")

val watermarkFontAssets = linkedMapOf(
    "watermark_jost_variable.ttf.b64" to "jost_watermark.ttf",
    "watermark_inter_variable.ttf.b64" to "inter_watermark.ttf",
    "watermark_ibm_plex_mono_regular.ttf.b64" to "ibm_plex_mono_watermark.ttf"
).map { (sourceName, resourceName) ->
    layout.projectDirectory.file("src/main/assets/fonts/$sourceName") to
        kk7FontResourceDirectory.file(resourceName)
}

val generateKk7FontResource = tasks.register("generateKk7FontResource") {
    val watermarkSources = watermarkFontAssets.map { it.first }
    val watermarkOutputs = watermarkFontAssets.map { it.second }
    inputs.file(kk7FontSource)
    inputs.files(watermarkSources)
    outputs.file(kk7FontResource)
    outputs.files(watermarkOutputs)
    doLast {
        val destination = kk7FontResource.asFile
        destination.parentFile.mkdirs()
        GZIPInputStream(kk7FontSource.asFile.inputStream()).use { input ->
            destination.outputStream().use { output -> input.copyTo(output) }
        }
        val signature = destination.inputStream().use { it.readNBytes(4) }
        check(signature.contentEquals(byteArrayOf(0, 1, 0, 0))) {
            "KK7 font did not decompress to a valid TrueType resource."
        }
        check(destination.length() > 4_000L) {
            "KK7 font resource is unexpectedly small."
        }

        watermarkFontAssets.forEach { (source, resource) ->
            val encoded = source.asFile.readText(Charsets.US_ASCII)
            val bytes = Base64.getMimeDecoder().decode(encoded)
            check(bytes.size > 4_000 && bytes.copyOfRange(0, 4).contentEquals(byteArrayOf(0, 1, 0, 0))) {
                "Watermark font ${source.asFile.name} is not a valid TrueType font."
            }
            resource.asFile.parentFile.mkdirs()
            resource.asFile.writeBytes(bytes)
        }
    }
}

// Saira Semi Condensed is bundled as the three static OFL weights requested
// by the watermark renderer. These exact upstream files are placed in res/font
// before Android resource merging so both preview and exported JPEG use the same font.
val sairaFontFiles = linkedMapOf(
    "SairaSemiCondensed-Regular.ttf" to "saira_semicondensed_regular.ttf",
    "SairaSemiCondensed-Medium.ttf" to "saira_semicondensed_medium.ttf",
    "SairaSemiCondensed-SemiBold.ttf" to "saira_semicondensed_semibold.ttf",
    "SairaSemiCondensed-Bold.ttf" to "saira_semicondensed_bold.ttf"
)
val sairaFontOutputFiles = sairaFontFiles.values.map { kk7FontResourceDirectory.file(it) }
val sairaLicenseFile = layout.projectDirectory.file("src/main/assets/fonts/SAIRA-OFL.txt")

val downloadSairaFontResources = tasks.register("downloadSairaFontResources") {
    outputs.files(sairaFontOutputFiles)
    outputs.file(sairaLicenseFile)
    doLast {
        val upstream = "https://raw.githubusercontent.com/Omnibus-Type/Saira/master/Saira/fonts/ttf/"
        sairaFontFiles.forEach { (upstreamName, resourceName) ->
            val destination = kk7FontResourceDirectory.file(resourceName).asFile
            if (!destination.isFile || destination.length() < 20_000L) {
                destination.parentFile.mkdirs()
                val connection = URL(upstream + upstreamName).openConnection() as HttpURLConnection
                connection.connectTimeout = 20_000
                connection.readTimeout = 30_000
                connection.setRequestProperty("User-Agent", "FujiFilm-Mode-Android-Build")
                connection.getInputStream().use { input ->
                    destination.outputStream().use { output -> input.copyTo(output) }
                }
            }
            val signature = destination.inputStream().use { it.readNBytes(4) }
            check(signature.contentEquals(byteArrayOf(0, 1, 0, 0)) && destination.length() > 20_000L) {
                "Downloaded Saira font $upstreamName is not a valid TrueType resource."
            }
        }
        if (!sairaLicenseFile.asFile.isFile || sairaLicenseFile.asFile.length() < 500L) {
            sairaLicenseFile.asFile.parentFile.mkdirs()
            val licenseUrl = "https://raw.githubusercontent.com/Omnibus-Type/Saira/master/OFL.txt"
            val connection = URL(licenseUrl).openConnection() as HttpURLConnection
            connection.connectTimeout = 20_000
            connection.readTimeout = 30_000
            connection.setRequestProperty("User-Agent", "FujiFilm-Mode-Android-Build")
            connection.getInputStream().use { input ->
                sairaLicenseFile.asFile.outputStream().use { output -> input.copyTo(output) }
            }
        }
    }
}

// The Android source set receives an ordinary directory, not a Provider. Both
// the KK7 resources and Saira static weights are ready before Android merging.
android.sourceSets.getByName("main").res.srcDir(kk7FontResourceDirectory.asFile)
// The camera reference UI is bundled compressed so the whole source can be tracked as one
// deterministic input. It is expanded into a generated Kotlin source directory before compile.
val fuji320UiArchive = layout.projectDirectory.file("src/main/assets/fuji320_camera_ui.kt.gz.b64")
val fuji320UiGeneratedSource = layout.projectDirectory.file("src/main/java/com/example/camui/CameraUi.kt")
val generateFuji320ReferenceUi = tasks.register("generateFuji320ReferenceUi") {
    inputs.file(fuji320UiArchive)
    outputs.file(fuji320UiGeneratedSource)
    doLast {
        val encoded = fuji320UiArchive.asFile.readText(Charsets.US_ASCII)
        val packed = Base64.getMimeDecoder().decode(encoded)
        val output = ByteArrayOutputStream()
        GZIPInputStream(ByteArrayInputStream(packed)).use { it.copyTo(output) }
        var source = output.toString(Charsets.UTF_8.name())
        if (!source.contains("import androidx.compose.ui.graphics.graphicsLayer")) {
            source = source.replace(
                "package com.example.camui",
                "package com.example.camui\nimport androidx.compose.ui.graphics.graphicsLayer"
            )
        }
        val batteryCanvasOld = """    Canvas(m) {
        val w = size.width; val h = size.height; val bw = w * 0.92f; val sw = h * 0.09f"""
        val batteryCanvasNew = """    Canvas(
        m.graphicsLayer {
            shadowElevation = 3.dp.toPx()
            shape = RoundedCornerShape(4.dp)
            clip = false
        }
    ) {
        val w = size.width; val h = size.height; val bw = w * 0.92f; val sw = h * 0.09f"""
        check(source.contains(batteryCanvasOld)) { "Battery icon drawing source anchor missing." }
        source = source.replace(batteryCanvasOld, batteryCanvasNew)


        // Scale helpers must work inside nested Compose scopes such as RowScope and
        // AnimatedVisibilityScope. Use screen configuration rather than implicit receivers.
        source = source.replace(
            "private fun BoxWithConstraintsScope.fs(px: Float): TextUnit = (px * maxWidth.value / RW).sp",
            "@Composable\nprivate fun fs(px: Float): TextUnit = (px * LocalConfiguration.current.screenWidthDp.toFloat() / RW).sp"
        )
        source = source.replace(
            "private fun BoxWithConstraintsScope.d(px: Float): Dp = maxWidth * (px / RW)",
            "@Composable\nprivate fun d(px: Float): Dp = (LocalConfiguration.current.screenWidthDp.toFloat() * (px / RW)).dp"
        )
        source = source.replace(
            "private fun BoxWithConstraintsScope.CameraFilterRow(",
            "private fun CameraFilterRow("
        )
        // Also accept a source archive that already contains the receiver-free signatures.
        if (source.contains("private fun fs(px: Float): TextUnit") &&
            !source.contains("@Composable\nprivate fun fs(px: Float): TextUnit")
        ) {
            source = source.replace(
                "private fun fs(px: Float): TextUnit",
                "@Composable\nprivate fun fs(px: Float): TextUnit"
            )
        }
        if (source.contains("private fun d(px: Float): Dp") &&
            !source.contains("@Composable\nprivate fun d(px: Float): Dp")
        ) {
            source = source.replace(
                "private fun d(px: Float): Dp",
                "@Composable\nprivate fun d(px: Float): Dp"
            )
        }
        check(source.contains("@Composable\nprivate fun fs(px: Float): TextUnit")) {
            "Fuji 3.2 source generator could not promote fs() to a composable helper."
        }
        check(source.contains("@Composable\nprivate fun d(px: Float): Dp")) {
            "Fuji 3.2 source generator could not promote d() to a composable helper."
        }
        check(source.contains("private fun CameraFilterRow(")) {
            "Fuji 3.2 source generator could not remove the nested CameraFilterRow receiver."
        }
        if (!source.contains("import androidx.compose.ui.platform.LocalConfiguration")) {
            source = source.replace(
                "import androidx.compose.ui.platform.LocalHapticFeedback",
                "import androidx.compose.ui.platform.LocalConfiguration\nimport androidx.compose.ui.platform.LocalHapticFeedback"
            )
        }
        if (!source.contains("import androidx.compose.foundation.layout.fillMaxWidth")) {
            source = source.replace(
                "package com.example.camui",
                "package com.example.camui\n\nimport androidx.compose.foundation.layout.fillMaxWidth",
                ignoreCase = false
            )
        }

        // 3.2.0 geometry corrections from the supplied 1846×852 reference.
        val geometryReplacements = listOf(
            "drawRect(Brush.verticalGradient(listOf(Color(0xFF1B1C1E), Color(0xFF070708))))" to "drawRect(Brush.verticalGradient(listOf(Color(0xFF1B1B1B), Color(0xFF111111))))",
            "        // thanh trên\n        drawRect(\n            Brush.verticalGradient(listOf(Color(0xFF2B2C2F), Color(0xFF0B0B0C))),\n            size = Size(size.width, py(72f)),\n        )\n        drawLine(Color(0x66FFFFFF), Offset(0f, py(72f)), Offset(size.width, py(72f)), py(1.5f))\n        for (i in 0..2) {\n            drawLine(\n                Color(0xFF9A9DA1), Offset(px(300f + i * 22f), py(62f)), Offset(px(345f + i * 22f), py(10f)),\n                px(5f), StrokeCap.Round,\n            )\n        }\n" to "",
            "Offset(px(10f), py(75f)), Size(px(1275f), py(715f)), CornerRadius(px(60f))" to "Offset(px(98f), py(24f)), Size(px(1030f), py(768f)), CornerRadius(px(76f))",
            "Offset(px(1095f), py(85f)), Size(px(190f), py(695f)), CornerRadius(px(30f))" to "Offset(px(1018f), py(96f)), Size(px(110f), py(580f)), CornerRadius(px(22f))",
            "Offset(px(1095f), py(85f)), Size(px(190f), py(695f)),\n            CornerRadius(px(30f))" to "Offset(px(1018f), py(96f)), Size(px(110f), py(580f)),\n            CornerRadius(px(22f))",
            "Box(r(1262f, 92f, 640f, 698f)" to "Box(r(1180f, 95f, 565f, 297f)",
            "r(18f, 22f, 52f, 52f)" to "r(18f, 48f, 52f, 52f)",
            "r(30f, 92f, 1075f, 680f)" to "r(112f, 48f, 913f, 682f)",
            "(30f + state.afX * 1075f)" to "(112f + state.afX * 913f)",
            "(92f + state.afY * 680f)" to "(48f + state.afY * 682f)",
            "r(1128f, 140f, 124f, 173f)" to "r(1028f, 110f, 84f, 80f)",
            "r(1128f, 348f, 124f, 167f)" to "r(1028f, 210f, 84f, 133f)",
            "r(1128f, 548f, 124f, 160f)" to "r(1028f, 377f, 84f, 164f)",
            "r(1302f, 96f, 584f, 300f)" to "r(1180f, 95f, 565f, 297f)",
            "r(1310f, 151f, 302f, 54f)" to "r(1188f, 151f, 300f, 54f)",
            "r(1310f, 211f, 302f, 54f)" to "r(1188f, 211f, 300f, 54f)",
            "r(1310f, 271f, 302f, 54f)" to "r(1188f, 271f, 300f, 54f)",
            "r(1620f, 126f, 232f, 246f)" to "r(1488f, 130f, 230f, 234f)",
            "r(1312f, 337f, 70f, 38f)" to "r(1214f, 337f, 45f, 38f)",
            "r(1370f, 338f, 265f, 36f)" to "r(1260f, 338f, 180f, 36f)",
            "r(1638f, 337f, 66f, 38f)" to "r(1448f, 337f, 62f, 38f)",
            "r(1310f, 418f, 180f, 48f)" to "r(1182f, 405f, 150f, 42f)",
            "r(1503f, 418f, 346f, 48f)" to "r(1344f, 405f, 222f, 42f)",
            "r(1512f, 418f, 328f, 20f)" to "r(1352f, 405f, 205f, 20f)",
            "r(1510f, 440f, 328f, 22f)" to "r(1350f, 425f, 205f, 18f)",
            "r(1720f, 327f, 98f, 105f)" to "r(1598f, 417f, 150f, 155f)",
            "r(1720f, 453f, 98f, 107f)" to "r(1598f, 581f, 150f, 154f)",
            "r(1368f, 515f, 235f, 235f)" to "r(1268f, 502f, 244f, 244f)",
            "r(540f, 795f, 220f, 55f)" to "r(438f, 734f, 235f, 43f)",
            "r(520f, 795f, 260f, 55f)" to "r(438f, 734f, 235f, 43f)",
            "val ly = py(818f)" to "val ly = py(752f)",
            "Offset(px(133f), ly), Offset(px(478f), ly)" to "Offset(px(150f), ly), Offset(px(436f), ly)",
            "Offset(px(823f), ly), Offset(px(1730f), ly)" to "Offset(px(672f), ly), Offset(px(1074f), ly)",
            "val left = if (selected) C.Yellow else Color(0xFFFF5A7A)" to "val left = if (selected) C.Yellow else C.White",
            "val right = if (selected) C.Yellow else Color(0xFF38C8FF)" to "val right = if (selected) C.Yellow else C.White",
            "TopBar(state, actions)" to "",
            "ExposureScale(state.ev)" to "",
            "Leather(leather, state.lightUi)" to ""
        )
        for ((before, after) in geometryReplacements) {
            if (before.isNotEmpty() && !source.contains(before)) {
                check(before == "TopBar(state, actions)" || before == "ExposureScale(state.ev)" || before == "Leather(leather, state.lightUi)") {
                    "Fuji 3.2 reference UI geometry anchor not found: $before"
                }
            }
            source = source.replace(before, after)
        }

        val previewGestureBox = """            Box(
                Modifier.fillMaxSize().pointerInput(Unit) {
                    detectTransformGestures { _, _, zoom, _ -> if (zoom != 1f) a.onPinch(zoom) }
                }
            )"""
        val previewGestureBoxFixed = """            Box(
                Modifier.fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, _, zoom, _ -> if (zoom != 1f) a.onPinch(zoom) }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { point ->
                                a.onTapFocus(
                                    (point.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                                    (point.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                )
                            },
                            onLongPress = {
                                a.onAfL()
                                a.onAeL()
                            }
                        )
                    }
            )"""
        check(source.contains(previewGestureBox)) { "Fuji 3.2 preview gesture anchor not found." }
        source = source.replace(previewGestureBox, previewGestureBoxFixed)

        // The preview has no W/T zoom slider over the live image: zoom keys sit at far right.
        source = source.replace("            Box(r(335f, 105f, 55f, 45f), Alignment.Center) { Tx(\"W\", fs(28f)) }\n", "")
        source = source.replace("            ZoomBar(r(402f, 115f, 385f, 25f), state.zoom01, state.zoomText, fs(24f), actions.onZoomFraction, actions.onZoomFinished)\n", "")
        source = source.replace("            Box(r(793f, 105f, 40f, 45f), Alignment.Center) { Tx(\"T\", fs(28f)) }\n", "")
        source = source.replace("            ExposureScale(state.ev)\n", "")
        source = source.replace("            Box(r(50f, 645f, 44f, 46f).border(d(2f), C.White, RoundedCornerShape(d(4f))), Alignment.Center) {\n                Column(horizontalAlignment = Alignment.CenterHorizontally) {\n                    Tx(state.dr.take(2), fs(19f))\n                    Tx(state.dr.drop(2), fs(19f))\n                }\n            }\n", "")

        // T is the upper telephoto key; W is the lower wide-angle key.
        val zoomMinusHandler = """onHold = { actions.onZoomStep(-1) }, onHoldEnd = actions.onZoomFinished,
            onClick = { actions.onZoomStepTap(-1) },"""
        val zoomPlusHandler = """onHold = { actions.onZoomStep(1) }, onHoldEnd = actions.onZoomFinished,
            onClick = { actions.onZoomStepTap(1) },"""
        check(source.contains(zoomMinusHandler) && source.contains(zoomPlusHandler)) {
            "Fuji 3.2 T/W zoom handlers not found."
        }
        source = source.replace(zoomMinusHandler, "__FUJI_ZOOM_PLUS__")
        source = source.replace(zoomPlusHandler, zoomMinusHandler)
        source = source.replace("__FUJI_ZOOM_PLUS__", zoomPlusHandler)

        // Port the supplied CameraUi (2).kt frame callback into the generated camera UI.
        // The legacy onHold/onClick callbacks remain as fallbacks and for single taps.
        val zoomDeltaActionAnchor = """    val onZoomStep: (Int) -> Unit = {},"""
        check(source.contains(zoomDeltaActionAnchor)) { "CameraUiActions onZoomStep anchor missing." }
        source = source.replace(
            zoomDeltaActionAnchor,
            zoomDeltaActionAnchor + "\n    val onZoomDelta: ((Float) -> Unit)? = null,"
        )
        if (!source.contains("import androidx.compose.runtime.withFrameNanos")) {
            source = source.replace(
                "import androidx.compose.runtime.rememberUpdatedState",
                "import androidx.compose.runtime.rememberUpdatedState\nimport androidx.compose.runtime.withFrameNanos"
            )
        }
        val metalButtonHoldAnchor = """    onHoldEnd: (() -> Unit)? = null,
    onClick: () -> Unit,"""
        check(source.contains(metalButtonHoldAnchor)) { "MetalButton onHoldEnd parameter anchor missing." }
        source = source.replace(
            metalButtonHoldAnchor,
            """    onHoldEnd: (() -> Unit)? = null,
    onHoldFrame: ((Float) -> Unit)? = null,
    onClick: () -> Unit,"""
        )
        val metalButtonStateAnchor = """    val holdEnd by rememberUpdatedState(onHoldEnd)
    val scale by animateFloatAsState"""
        check(source.contains(metalButtonStateAnchor)) { "MetalButton hold callback state anchor missing." }
        source = source.replace(
            metalButtonStateAnchor,
            """    val holdEnd by rememberUpdatedState(onHoldEnd)
    val holdFrame by rememberUpdatedState(onHoldFrame)
    val scale by animateFloatAsState"""
        )
        val metalButtonLoopAnchor = """                        val h = hold
                        val job = if (h != null) scope.launch {
                            delay(350)
                            while (true) { fired[0] = true; h(); delay(70) }
                        } else null
                        tryAwaitRelease()
                        job?.cancel()
                        if (h != null) holdEnd?.invoke()"""
        check(source.contains(metalButtonLoopAnchor)) { "MetalButton legacy hold loop anchor missing." }
        source = source.replace(
            metalButtonLoopAnchor,
            """                        val h = hold
                        val hf = holdFrame
                        val job = if (hf != null) scope.launch {
                            delay(350)
                            var last = withFrameNanos { it }
                            while (true) {
                                val now = withFrameNanos { it }
                                fired[0] = true
                                hf(((now - last) / 1_000_000f / 70f).coerceIn(0f, 3f))
                                last = now
                            }
                        } else if (h != null) scope.launch {
                            delay(350)
                            while (true) { fired[0] = true; h(); delay(70) }
                        } else null
                        tryAwaitRelease()
                        job?.cancel()
                        if (h != null || hf != null) holdEnd?.invoke()"""
        )
        val positiveHoldAnchor = """onHold = { actions.onZoomStep(1) }, onHoldEnd = actions.onZoomFinished,
            onClick = { actions.onZoomStepTap(1) },"""
        val negativeHoldAnchor = """onHold = { actions.onZoomStep(-1) }, onHoldEnd = actions.onZoomFinished,
            onClick = { actions.onZoomStepTap(-1) },"""
        check(source.contains(positiveHoldAnchor) && source.contains(negativeHoldAnchor)) {
            "T/W zoom hold anchors missing after button direction normalization."
        }
        source = source.replace(
            positiveHoldAnchor,
            """onHold = { actions.onZoomStep(1) }, onHoldEnd = actions.onZoomFinished,
            onHoldFrame = actions.onZoomDelta?.let { zd -> { frameDelta: Float -> zd(frameDelta) } },
            onClick = { actions.onZoomStepTap(1) },"""
        )
        source = source.replace(
            negativeHoldAnchor,
            """onHold = { actions.onZoomStep(-1) }, onHoldEnd = actions.onZoomFinished,
            onHoldFrame = actions.onZoomDelta?.let { zd -> { frameDelta: Float -> zd(-frameDelta) } },
            onClick = { actions.onZoomStepTap(-1) },"""
        )
        check(source.contains("zd(frameDelta)") && source.contains("zd(-frameDelta)")) {
            "Per-frame zoom callback was not generated for both T and W."
        }
        source = source.replace("""Tx("W", fs(66f))""", """Tx("__FUJI_ZOOM_TOP__", fs(66f))""")
        source = source.replace("""Tx("T", fs(66f))""", """Tx("W", fs(66f))""")
        source = source.replace("""Tx("__FUJI_ZOOM_TOP__", fs(66f))""", """Tx("T", fs(66f))""")

        // Replace the old wide, multi-column overlay with the compact two-line reference HUD.
        val hudStart = source.indexOf("@Composable\nprivate fun BoxWithConstraintsScope.Hud(")
        val hudEnd = source.indexOf("\n// ---------------------------------------------------------------------\n// 10. MÀN CHỤP HOÀN CHỈNH", hudStart)
        check(hudStart >= 0 && hudEnd > hudStart) { "Fuji 3.2 HUD replacement anchors not found." }
        val hudReplacement = """
@Composable
private fun HudText(
    text: String,
    size: TextUnit,
    color: Color = C.White,
    align: TextAlign = TextAlign.Center,
    modifier: Modifier = Modifier,
    family: FontFamily = FontFamily.SansSerif
) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val outlineWidth = with(density) { 0.6.dp.toPx() }
    val textShadow = androidx.compose.ui.graphics.Shadow(
        color = Color.Black.copy(alpha = 0.85f),
        offset = Offset(0f, with(density) { 1.5.dp.toPx() }),
        blurRadius = with(density) { 4.dp.toPx() }
    )
    val fillStyle = TextStyle(
        color = color,
        fontSize = size,
        fontWeight = FontWeight.Bold,
        fontFamily = family,
        textAlign = align,
        shadow = textShadow
    )
    val outlineStyle = fillStyle.copy(
        color = Color.Black.copy(alpha = 0.5f),
        shadow = null,
        drawStyle = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth)
    )
    Box(modifier) {
        BasicText(text, Modifier.matchParentSize(), style = outlineStyle)
        BasicText(text, style = fillStyle)
    }
}

@Composable
private fun BoxWithConstraintsScope.Hud(s: CameraUiState) {
    val dateTime = java.text.SimpleDateFormat("dd/MM/yyyy | HH:mm:ss", Locale.getDefault()).format(java.util.Date())
    val timerValue = if (s.countdown > 0) s.countdown else s.timerSeconds
    Row(
        r(184f, 608f, 330f, 32f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(d(7f))
    ) {
        Column(
            Modifier.width(d(74f)),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(d(1f))
        ) {
            if (s.isProcessing) HudText("ĐANG XỬ LÝ", fs(9f), Color(0xFF72E5F0), family = FontFamily.SansSerif)
            BatteryIcon(Modifier.width(d(56f)).height(d(23f)), s.batteryPct, s.batteryLook)
        }
        Row(
            Modifier.width(d(125f)).height(d(27f)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(d(4f))
        ) {
            HudText("EV : " + String.format(Locale.US, "%.1f", s.ev), fs(20f), C.White, family = FontFamily.SansSerif)
            if (timerValue > 0) {
                HudText("◷", fs(18f), Color(0xFF79E8F0), family = FontFamily.SansSerif)
                HudText(timerValue.toString() + "s", fs(15f), C.White, family = FontFamily.SansSerif)
            }
        }
    }
    Row(
        r(184f, 650f, 790f, 32f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(d(20f))
    ) {
        HudText(s.ss, fs(26f), C.White, family = FontFamily.SansSerif)
        HudText(s.iso, fs(26f), C.White, family = FontFamily.SansSerif)
        HudText(s.kelvin, fs(26f), C.White, family = FontFamily.SansSerif)
        Box(Modifier.width(d(1.5f)).height(d(25f)).background(Color.White.copy(alpha = 0.72f)))
        HudText(dateTime, fs(24f), C.White, family = FontFamily.SansSerif)
    }
}"""
        source = source.substring(0, hudStart) + hudReplacement + source.substring(hudEnd)

        // Keep the compact, icon-only physical camera keys shown in the reference.
        source = source.replace("Modifier.fillMaxWidth().height(d(37f)).padding(vertical = d(2f))",
            "Modifier.fillMaxWidth().height(d(56f)).padding(vertical = d(3f))")
        source = source.replace("""        Tx("F", fs(15f), if (selected) C.Yellow else C.White)
        Spacer(Modifier.width(d(8f)))
        Tx(name, fs(15f), if (lightUi) Color.Black else Color.White, align = TextAlign.Start, modifier = Modifier.weight(1f))
        if (selected) Tx("✓", fs(17f), C.Orange)""", """        Tx(
            name,
            fs(15f),
            if (lightUi) Color.Black else Color.White,
            align = TextAlign.Start,
            modifier = Modifier.weight(1f)
        )""")
        source = source.replace("""                    IconAlbum(Modifier.size(d(46f)), C.White)
                    Spacer(Modifier.height(d(10f)))
                    Tx("Album", fs(22f))""", """                    IconAlbum(Modifier.size(d(60f)), C.White)""")
        source = source.replace(
            "IconAlbum(Modifier.size(d(60f)), C.White)",
            """if (state.albumThumbnail == null) {
                IconAlbum(Modifier.size(d(60f)), C.White)
            } else {
                Image(
                    bitmap = state.albumThumbnail!!,
                    contentDescription = "Ảnh gần nhất",
                    modifier = Modifier.size(d(54f))
                        .clip(RoundedCornerShape(d(9f)))
                        .border(d(1.5f), C.White, RoundedCornerShape(d(9f))),
                    contentScale = ContentScale.Crop
                )
            }"""
        )
        source = source.replace("""                IconFilter(Modifier.size(d(66f)), state.filterOn)
                Spacer(Modifier.height(d(10f)))
                Tx("BỘ LỌC", fs(22f))""", """                IconFilter(Modifier.size(d(66f)), state.filterOn)""")
        source = source.replace("""                IconMenu(Modifier.size(d(46f)), C.White)
                Spacer(Modifier.height(d(8f)))
                Tx("SETTING", fs(22f))""", """                IconMenu(Modifier.size(d(60f)), C.White)""")
        source = source.replace("            Box(r(1448f, 337f, 62f, 38f), Alignment.CenterStart) { Tx(evText, fs(22f), align = TextAlign.Start) }\n", "")

        // Animate the inline filter list instead of replacing the whole camera panel abruptly.
        source = source.replace(
            "import androidx.compose.animation.core.LinearEasing",
            "import androidx.compose.animation.AnimatedVisibility\nimport androidx.compose.animation.fadeIn\nimport androidx.compose.animation.fadeOut\nimport androidx.compose.animation.core.LinearEasing"
        )
        if (!source.contains("import androidx.compose.foundation.lazy.items")) {
            source = source.replace(
                "package com.example.camui",
                "package com.example.camui\nimport androidx.compose.foundation.lazy.items"
            )
        }
        val filterPanelOld = """            if (state.filterExpanded) {
                Column(Modifier.fillMaxSize().padding(d(10f)).verticalScroll(rememberScrollState())) {
                    Row(Modifier.fillMaxWidth().padding(bottom = d(8f)), verticalAlignment = Alignment.CenterVertically) {
                        Tx("FUJIFILM", fs(19f), if (state.lightUi) Color.Black else Color.White, align = TextAlign.Start)
                        Spacer(Modifier.weight(1f))
                        Tx("${'$'}{state.filterCount}/${'$'}{state.filterCount}", fs(16f), C.Green)
                    }
                    CameraFilterRow("None", "Không (ảnh gốc)", state.activeFilterId == "None", state.lightUi) { a.onFilterSelect("None") }
                    state.filterRows.forEach { row ->
                        CameraFilterRow(row.first, row.second, state.activeFilterId == row.first, state.lightUi) { a.onFilterSelect(row.first) }
                    }
                }
            } else {
                Column(Modifier.fillMaxSize().padding(d(16f)), verticalArrangement = Arrangement.spacedBy(d(6f))) {
                    Tx(state.lunaSummary, fs(21f), if (state.lightUi) Color.Black else C.White, align = TextAlign.Start)
                    state.cameraSummary.take(5).forEach { line ->
                        Tx(line, fs(18f), if (state.lightUi) Color(0xFF262626) else C.White, align = TextAlign.Start)
                    }
                }
            }"""
        val filterPanelNew = """            if (!state.filterExpanded) {
                Column(Modifier.fillMaxSize().padding(d(16f)), verticalArrangement = Arrangement.spacedBy(d(6f))) {
                    Tx(state.lunaSummary, fs(21f), if (state.lightUi) Color.Black else C.White, align = TextAlign.Start)
                    state.cameraSummary.take(5).forEach { line ->
                        Tx(line, fs(18f), if (state.lightUi) Color(0xFF262626) else C.White, align = TextAlign.Start)
                    }
                }
            }
            AnimatedVisibility(
                visible = state.filterExpanded,
                enter = fadeIn(tween(160)),
                exit = fadeOut(tween(110))
            ) {
                androidx.compose.foundation.lazy.LazyColumn(
                    Modifier.fillMaxSize().padding(d(10f)),
                    verticalArrangement = Arrangement.spacedBy(d(4f))
                ) {
                    item(key = "filter-header") {
                        Row(Modifier.fillMaxWidth().padding(bottom = d(4f)), verticalAlignment = Alignment.CenterVertically) {
                            Tx("FUJIFILM", fs(19f), if (state.lightUi) Color.Black else Color.White, align = TextAlign.Start)
                            Spacer(Modifier.weight(1f))
                            Tx(state.filterCount.toString() + "/" + state.filterCount.toString(), fs(16f), C.White)
                        }
                    }
                    item(key = "filter-original") {
                        CameraFilterRow("None", "Không (ảnh gốc)", state.activeFilterId == "None", state.lightUi) {
                            a.onFilterSelect("None")
                        }
                    }
                    items(state.filterRows, key = { row -> row.first }) { row ->
                        CameraFilterRow(row.first, row.second, state.activeFilterId == row.first, state.lightUi) {
                            a.onFilterSelect(row.first)
                        }
                    }
                }
            }"""
        check(source.contains(filterPanelOld)) { "Fuji 3.2 filter panel animation anchor not found." }
        val filterSwatchHelper = """@Composable
private fun FilterLookSwatch(id: String, selected: Boolean) {
    val key = id.lowercase()
    val colours = when {
        key.contains("acros") || key.contains("mono") || key.contains("tri_x") || key.contains("t_max") ->
            listOf(Color(0xFF17191B), Color(0xFF777B7E), Color(0xFFE7E7E4))
        key.contains("velvia") || key.contains("vivid") || key.contains("positive") || key.contains("ektar") ->
            listOf(Color(0xFFB82F4A), Color(0xFF238B76), Color(0xFFFFC34D))
        key.contains("eterna") || key.contains("s_log") || key.contains("soft_log") ->
            listOf(Color(0xFF172C42), Color(0xFF56757B), Color(0xFFB7AA91))
        key.contains("800t") || key.contains("cool") || key.contains("zeiss_cool") ->
            listOf(Color(0xFF164D78), Color(0xFF25A7B7), Color(0xFFB4A1C8))
        key.contains("gold") || key.contains("warm") || key.contains("nostalgic") ->
            listOf(Color(0xFF75432D), Color(0xFFD99A48), Color(0xFFF0D4A0))
        key.contains("portra") || key.contains("400h") || key.contains("astia") ->
            listOf(Color(0xFF805C62), Color(0xFFD29F86), Color(0xFFF0D6B4))
        key.contains("chrome") || key.contains("negative") ->
            listOf(Color(0xFF253F50), Color(0xFF68858A), Color(0xFFD2B28A))
        key.contains("bleach") || key.contains("street") || key.contains("leica") ->
            listOf(Color(0xFF202A32), Color(0xFF8A9291), Color(0xFFC5B69D))
        key.contains("agfa") ->
            listOf(Color(0xFF405D48), Color(0xFFB87956), Color(0xFFD9C4A2))
        else -> {
            val palettes = listOf(
                listOf(Color(0xFF5E778C), Color(0xFFD4AE82), Color(0xFF39454E)),
                listOf(Color(0xFFB55E4F), Color(0xFFE2B67A), Color(0xFF45343D)),
                listOf(Color(0xFF3E765F), Color(0xFFBACB92), Color(0xFF263F38)),
                listOf(Color(0xFF4E5E9B), Color(0xFFB7A0D2), Color(0xFF303A61)),
                listOf(Color(0xFF7A4B77), Color(0xFFDAA6BD), Color(0xFF452D4B)),
                listOf(Color(0xFF355F72), Color(0xFF8CC7CE), Color(0xFF243D50)),
                listOf(Color(0xFF8C7545), Color(0xFFD6CB9A), Color(0xFF4E4633)),
                listOf(Color(0xFF6E7480), Color(0xFFC0C8CD), Color(0xFF343B43))
            )
            palettes[(key.hashCode() and Int.MAX_VALUE) % palettes.size]
        }
    }
    Box(
        Modifier.size(d(54f), d(28f))
            .clip(RoundedCornerShape(d(7f)))
            .border(d(if (selected) 2f else 1f), if (selected) Color(0xFF70E5EE) else Color(0xFF8A9297), RoundedCornerShape(d(7f)))
    ) {
        Row(Modifier.fillMaxSize()) {
            colours.forEach { colour ->
                Box(Modifier.weight(1f).fillMaxHeight().background(colour))
            }
        }
        Box(Modifier.fillMaxWidth().height(d(4f)).align(Alignment.BottomCenter).background(Color(0x66808080)))
    }
}

"""
        source = source.replace("@Composable\nprivate fun CameraFilterRow(", filterSwatchHelper + "@Composable\nprivate fun CameraFilterRow(")
        source = source.replace(filterPanelOld, filterPanelNew)
        check(source.contains("private fun FilterLookSwatch(")) {
            "4.1 filter swatch helper was not generated."
        }
        check(source.contains("state.albumThumbnail")) {
            "4.1 recent-photo album slot was not generated."
        }
        source = source.replace(
            """                    state.filterRows.forEach { row ->
                        CameraFilterRow(row.first, row.second, state.activeFilterId == row.first, state.lightUi) { a.onFilterSelect(row.first) }
                    }""",
            """                    state.filterRows.forEach { row ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(9f))) {
                            FilterLookSwatch(row.first, state.activeFilterId == row.first)
                            Box(Modifier.weight(1f)) {
                                CameraFilterRow(row.first, row.second, state.activeFilterId == row.first, state.lightUi) { a.onFilterSelect(row.first) }
                            }
                        }
                    }"""
        )

        // The theme switch is in the narrow camera-body column, under Settings.
        val settingsButton = """        MetalButton(r(1028f, 377f, 84f, 164f), d(22f), onClick = actions.onSetting) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                IconMenu(Modifier.size(d(60f)), C.White)
            }
        }"""
        check(source.contains(settingsButton)) { "Fuji 3.2 Settings key anchor not found." }
        source = source.replace(settingsButton, settingsButton)
        // 3.5.0: restore the supplied leather body panel without changing camera geometry.
        source = source.replace(
            "Box(r(1180f, 95f, 565f, 297f).background(Color(0xFF87898B), RoundedCornerShape(d(42f))).border(d(2f), Color(0xFF55585A), RoundedCornerShape(d(42f))))",
            "Leather(leather, state.lightUi)"
        )
        source = source.replace(
            """                                a.onAfL()
                                a.onAeL()""",
            """                                a.onAfL()"""
        )
        source = source.replace(
            """            Tx("EV : " + String.format(Locale.US, "%.1f", s.ev), fs(21f), C.White, align = TextAlign.Start, family = FontFamily.SansSerif)""",
            """            Tx("EV : " + String.format(Locale.US, "%.1f", s.ev) + when {
                s.countdown > 0 -> "  ·  " + s.countdown + "s"
                s.timerSeconds > 0 -> "  ·  TMR " + s.timerSeconds + "s"
                else -> ""
            }, fs(21f), C.White, align = TextAlign.Start, family = FontFamily.SansSerif)"""
        )
        source = source.replace(
            """    Row(
        r(184f, 650f, 790f, 32f),""",
            """    if (s.batteryLow && s.batteryBlinkOn) {
        Box(r(184f, 580f, 155f, 23f), Alignment.CenterStart) {
            Tx("BATTERY LOW", fs(13f), C.Red, align = TextAlign.Start, family = FontFamily.SansSerif)
        }
    }
    Row(
        r(184f, 650f, 790f, 32f),"""
        )
        source = source.replace(
            """        // MÀN HÌNH PREVIEW""",
            """        MetalButton(r(18f, 110f, 52f, 52f), d(26f), if (state.timerSeconds > 0) C.Blue else null, onClick = actions.onTimerMenu) {
            Tx(if (state.timerSeconds > 0) state.timerSeconds.toString() + "s" else "TMR", fs(20f))
        }
        if (state.timerMenuVisible) {
            Row(
                Modifier.absoluteOffset(maxWidth * (78f / RW), maxHeight * (110f / RH))
                    .size(maxWidth * (300f / RW), maxHeight * (52f / RH))
                    .clip(RoundedCornerShape(d(12f)))
                    .background(Color(0xE91C252B))
                    .border(d(1.5f), Color(0xFF42D9EA), RoundedCornerShape(d(12f)))
                    .padding(d(4f)),
                horizontalArrangement = Arrangement.spacedBy(d(5f)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(3, 5, 10, 0).forEach { seconds ->
                    Box(
                        Modifier.weight(1f).fillMaxSize()
                            .clip(RoundedCornerShape(d(8f)))
                            .background(if (state.timerSeconds == seconds) Color(0xFF17616C) else Color(0xFF30383D))
                            .clickable { actions.onTimerSelect(seconds) },
                        contentAlignment = Alignment.Center
                    ) {
                        Tx(if (seconds == 0) "OFF" else seconds.toString() + "s", fs(18f), C.White)
                    }
                }
            }
        }
        // MÀN HÌNH PREVIEW"""
        )
        source = source.replace(
            """            if (!state.hideOsd) {
                val m = Color(0xCCFFFFFF); val w = 2f * u""",
            """            if (!state.hideOsd && state.levelVisible) {
                val centerX = (129f + 900f * 0.5f) * sx
                val centerY = (60f + 680f * 0.5f) * sy
                rotate(state.horizonRollDegrees, Offset(centerX, centerY)) {
                    val levelColor = if (kotlin.math.abs(state.horizonRollDegrees) <= 0.5f) C.Green else C.Yellow
                    drawLine(levelColor.copy(alpha = 0.85f), Offset(150f * sx, centerY), Offset(1008f * sx, centerY), 2.2f * u, StrokeCap.Round)
                    drawCircle(levelColor, 4f * u, Offset(centerX, centerY))
                }
            }
            if (!state.hideOsd) {
                val m = Color(0xCCFFFFFF); val w = 2f * u"""
        )
        source = source.replace(
            """        Tx("EV : " + String.format(Locale.US, "%.1f", s.ev), fs(21f), C.White, align = TextAlign.Start, family = FontFamily.SansSerif)""",
            """        Tx("EV : " + String.format(Locale.US, "%.1f", s.ev) + when {
                s.countdown > 0 -> "  ·  " + s.countdown + "s"
                s.timerSeconds > 0 -> "  ·  TMR " + s.timerSeconds + "s"
                else -> ""
            }, fs(21f), C.White, align = TextAlign.Start, family = FontFamily.SansSerif)"""
        )
        // Preserve the fully transformed source even when a generator invariant fails;
        // this is uploaded by the debug workflow so exact string anchors can be repaired.
        val diagnosticGeneratedUi = fuji320UiGeneratedSource.asFile
        diagnosticGeneratedUi.parentFile.mkdirs()
        diagnosticGeneratedUi.writeText(source, Charsets.UTF_8)

        check(source.startsWith("package com.example.camui")) {
            "Fuji 4.0 generated source lost its Kotlin package declaration."
        }
        val fuji410UiImports = listOf(
            "import androidx.compose.foundation.Image",
            "import androidx.compose.foundation.border",
            "import androidx.compose.foundation.layout.fillMaxHeight",
            "import androidx.compose.ui.draw.clip",
            "import androidx.compose.ui.layout.ContentScale",
            "import androidx.compose.ui.graphics.ImageBitmap"
        )
        fuji410UiImports.forEach { importLine ->
            if (!source.contains(importLine)) {
                source = source.replace(
                    "package com.example.camui",
                    "package com.example.camui\n" + importLine
                )
            }
        }
        check(source.contains("Leather(leather, state.lightUi)")) {
            "Fuji 4.0 right control panel did not receive its Leather background."
        }
        check(source.contains("state.timerMenuVisible")) {
            "Fuji 4.0 timer menu was not inserted into CameraUi."
        }
        check(source.contains("BATTERY LOW")) {
            "Fuji 4.0 battery warning HUD was not inserted into CameraUi."
        }
        source = source.replace(
            """    val batteryBlinkOn: Boolean = true,
)""",
            """    val batteryBlinkOn: Boolean = true,
    val albumThumbnail: ImageBitmap? = null,
    val isProcessing: Boolean = false,
)"""
        )
        check(source.contains("state.horizonRollDegrees")) {
            "Fuji 4.0 horizon level overlay was not inserted into CameraUi."
        }
        check(!source.contains("a.onAeL()")) {
            "Fuji 4.0 preview long-press still invokes the old AE lock callback."
        }
        source = source.replace(
            """    val afState: AfState = AfState.IDLE,
)""",
            """    val afState: AfState = AfState.IDLE,
    val timerSeconds: Int = 0,
    val timerMenuVisible: Boolean = false,
    val countdown: Int = 0,
    val levelVisible: Boolean = false,
    val horizonRollDegrees: Float = 0f,
    val batteryLow: Boolean = false,
    val batteryBlinkOn: Boolean = true,
    val albumThumbnail: ImageBitmap? = null,
    val isProcessing: Boolean = false,
    val zoomBarVisible: Boolean = false,
    val fullscreenPreview: Boolean = false,
    val nightShotEnabled: Boolean = false,
    val nightShotDurationSeconds: Int = 5,
)"""
        )
        check(source.contains("val albumThumbnail: ImageBitmap? = null")) {
            "4.1 recent-photo thumbnail state was not added to camera UI state."
        }
        check(source.contains("val isProcessing: Boolean = false")) {
            "4.1 processing status was not added to camera UI state."
        }
        check(source.contains("val zoomBarVisible: Boolean = false")) {
            "4.0 zoomBarVisible state field was not generated."
        }
        check(source.windowed("val zoomBarVisible: Boolean = false".length)
            .count { it == "val zoomBarVisible: Boolean = false" } == 1) {
            "CameraUi must contain exactly one zoomBarVisible state field."
        }
        check(source.contains("val fullscreenPreview: Boolean = false")) {
            "4.0 fullscreen preview state field was not generated."
        }
        check(source.contains("val nightShotEnabled: Boolean = false")) {
            "4.0 Night Shot enabled state field was not generated."
        }
        check(source.contains("val nightShotDurationSeconds: Int = 5")) {
            "4.0 Night Shot duration state field was not generated."
        }
        source = source.replace(
            """    val onKelvinFraction: (Float) -> Unit = {},
    val onZoomFinished: () -> Unit = {},""",
            """    val onKelvinFraction: (Float) -> Unit = {},
    val onShutterAuto: () -> Unit = {},
    val onIsoAuto: () -> Unit = {},
    val onKelvinAuto: () -> Unit = {},
    val onTimerMenu: () -> Unit = {},
    val onTimerSelect: (Int) -> Unit = {},
    val onZoomFinished: () -> Unit = {},"""
        )
        source = source.replace(
            """    onChange: (Float) -> Unit,
    onFinished: () -> Unit = {},
) {
    val current by rememberUpdatedState(onChange)
    var trackWidth by remember { mutableStateOf(1f) }""",
            """    onChange: (Float) -> Unit,
    onFinished: () -> Unit = {},
    onAuto: () -> Unit = {},
) {
    val current by rememberUpdatedState(onChange)
    var trackWidth by remember { mutableStateOf(1f) }
    var dragFraction by remember { mutableStateOf(fraction.coerceIn(0f, 1f)) }
    var isDragging by remember { mutableStateOf(false) }"""
        )
        source = source.replace(
            """                .pointerInput(Unit) {
                    detectHorizontalDragGestures(onDragEnd = onFinished, onDragCancel = onFinished) { change, _ ->
                        change.consume()
                        current((change.position.x / trackWidth).coerceIn(0f, 1f))
                    }
                }
                .pointerInput(Unit) { detectTapGestures { current((it.x / trackWidth).coerceIn(0f, 1f)); onFinished() } },""",
            """                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { start ->
                            isDragging = true
                            dragFraction = (start.x / trackWidth).coerceIn(0f, 1f)
                            current(dragFraction)
                        },
                        onDragEnd = { isDragging = false; onFinished() },
                        onDragCancel = { isDragging = false; onFinished() }
                    ) { change, _ ->
                        change.consume()
                        dragFraction = (change.position.x / trackWidth).coerceIn(0f, 1f)
                        current(dragFraction)
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures {
                        val selected = (it.x / trackWidth).coerceIn(0f, 1f)
                        dragFraction = selected
                        current(selected)
                        onFinished()
                    }
                },"""
        )
        source = source.replace(
            """drawCircle(Color.White, size.height * 0.43f, Offset(size.width * fraction.coerceIn(0f, 1f), cy))""",
            """drawCircle(Color.White, size.height * 0.43f, Offset(size.width * (if (isDragging) dragFraction else fraction).coerceIn(0f, 1f), cy))"""
        )
        source = source.replace(
            """        Box(Modifier.width(d(72f)), Alignment.CenterStart) { Tx(rightText, fs(18f), Color.White, align = TextAlign.Start) }""",
            """        Box(Modifier.width(d(66f)), Alignment.CenterEnd) {
            Tx(if (valueText == "AUTO" || valueText == "ISO AUTO") "--" else valueText, fs(14f), Color.White, align = TextAlign.End)
        }
        Box(
            Modifier.width(d(57f)).height(d(30f))
                .clip(RoundedCornerShape(d(9f)))
                .background(Color(0xFF26343A))
                .border(d(1f), Color(0xFF55DCE8), RoundedCornerShape(d(9f)))
                .clickable(onClick = onAuto),
            Alignment.Center
        ) { Tx(rightText, fs(14f), Color(0xFF7CF4F4)) }"""
        )
        source = source.replace(
            """            r(1188f, 151f, 300f, 54f), "SS", state.ss, state.shutter01, "AUTO", actions.onShutterFraction, actions.onSensorFinished
        )""",
            """            r(1188f, 151f, 300f, 54f), "SS", state.ss, state.shutter01, "AUTO", actions.onShutterFraction, actions.onSensorFinished,
            onAuto = actions.onShutterAuto
        )"""
        )
        source = source.replace(
            """            r(1188f, 211f, 300f, 54f), "ISO", state.iso, state.iso01, "AUTO", actions.onIsoFraction, actions.onSensorFinished
        )""",
            """            r(1188f, 211f, 300f, 54f), "ISO", state.iso, state.iso01, "AUTO", actions.onIsoFraction, actions.onSensorFinished,
            onAuto = actions.onIsoAuto
        )"""
        )
        source = source.replace(
            """            r(1188f, 271f, 300f, 54f), "K", state.kelvin, state.kelvin01, "AUTO", actions.onKelvinFraction, actions.onSensorFinished
        )""",
            """            r(1188f, 271f, 300f, 54f), "K", state.kelvin, state.kelvin01, "AUTO", actions.onKelvinFraction, actions.onSensorFinished,
            onAuto = actions.onKelvinAuto
        )"""
        )
        check(source.contains("val timerSeconds: Int = 0")) { "Camera timer state generation failed." }
        check(source.contains("onKelvinAuto")) { "Auto WB action generation failed." }
        check(source.contains("onAuto = actions.onShutterAuto")) { "SS Auto control not wired." }
        check(source.contains("isDragging) dragFraction")) { "Slider thumb tracking missing." }
        source = source.replace(
            """    val onAfL: () -> Unit = {},""",
            """    val onAfL: (Float, Float) -> Unit = { _, _ -> },"""
        )
        source = source.replace(
            """                            onLongPress = {
                                a.onAfL()
                            }""",
            """                            onLongPress = { point ->
                                a.onAfL(
                                    (point.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                                    (point.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                )
                            }"""
        )
        source = source.replace(
            """onClick = a.onAfL""",
            """onClick = { a.onAfL(0.5f, 0.5f) }"""
        )
        source = source.replace(
            """            onAfL = { s = s.copy(afLocked = !s.afLocked) },""",
            """            onAfL = { _, _ -> s = s.copy(afLocked = !s.afLocked) },"""
        )
        check(source.contains("val onAfL: (Float, Float) -> Unit")) { "AF-L touch coordinate callback not generated." }
        check(source.contains("point.x / size.width")) { "AF-L long press point not forwarded." }
        check(source.startsWith("package com.example.camui")) {
            "Fuji 3.2 reference UI archive has an invalid Kotlin package."
        }

        // 3.5.0 follow-up: add clean preview fullscreen and remove demo telemetry placeholders.
        source = source.replace(
            """    val batteryBlinkOn: Boolean = true,
)""",
            """    val batteryBlinkOn: Boolean = true,
    val fullscreenPreview: Boolean = false,
    val nightShotEnabled: Boolean = false,
    val nightShotDurationSeconds: Int = 5,
)"""
        )
        source = source.replace(
            """    val onTimerSelect: (Int) -> Unit = {},
    val onZoomFinished: () -> Unit = {},""",
            """    val onTimerSelect: (Int) -> Unit = {},
    val onFullscreenPreview: () -> Unit = {},
    val onCycleNightShot: () -> Unit = {},
    val onZoomFinished: () -> Unit = {},"""
        )
        source = source.replace(
            """val cameraSummary: List<String> = listOf("Template: 29°C", "CPU: -- | GPU: --", "1080P", "30FPS"),""",
            """val cameraSummary: List<String> = listOf("1080P", "30FPS"),"""
        )

        source = source.replace(
            """val lunaSummary: String = "LunaDream 3.0 · 180 MP",""",
            """val lunaSummary: String = "Original","""
        )
        source = source.replace(
            """Tx("LUNADREAM ${'$'}{state.lunaLabel ?: "3.0"}", fs(20f))""",
            """Tx(if (state.lunaLabel == null) "ORIGINAL" else "LUNADREAM ${'$'}{state.lunaLabel}", fs(20f))"""
        )
        check(source.contains("""if (state.lunaLabel == null) "ORIGINAL" """.trimEnd())) {
            "3.5.0 Original camera mode label missing."
        }

        source = source.replace(
            """    val torchEnabled: Boolean = false,""",
            """    val torchEnabled: Boolean = false,
    val flashPulseEnabled: Boolean = false,"""
        )
        val flashButtonOld = """        MetalButton(r(18f, 48f, 52f, 52f), d(26f), if (state.torchEnabled) C.Yellow else null, onClick = actions.onFlash) {
            IconFlash(Modifier.size(d(30f)), if (state.torchEnabled) C.Yellow else if (state.lightUi) Color.Black else Color.White)
        }"""
        val flashButtonNew = """        MetalButton(
            r(18f, 48f, 52f, 52f),
            d(26f),
            when {
                state.torchEnabled -> C.Yellow
                state.flashPulseEnabled -> Color(0xFF48C7F0)
                else -> null
            },
            onClick = actions.onFlash
        ) {
            if (state.torchEnabled) {
                IconTorch(Modifier.size(d(30f)), C.Yellow)
            } else {
                IconFlash(
                    Modifier.size(d(30f)),
                    if (state.flashPulseEnabled) Color(0xFF48C7F0)
                    else if (state.lightUi) Color.Black else Color.White
                )
            }
        }"""
        check(source.contains(flashButtonOld)) { "3.5.0 flash button template missing." }
        source = source.replace(flashButtonOld, flashButtonNew)
        source = source.replace(
            """@Composable
private fun IconLeaf(m: Modifier, c: Color) = Canvas(m) {""",
            """@Composable
private fun IconTorch(m: Modifier, c: Color) = Canvas(m) {
    val center = Offset(size.width * 0.5f, size.height * 0.5f)
    val inner = size.minDimension * 0.16f
    val outerStart = size.minDimension * 0.29f
    val outerEnd = size.minDimension * 0.43f
    drawCircle(c, inner, center)
    for (i in 0..7) {
        val angle = i * Math.PI / 4.0
        val dx = kotlin.math.cos(angle).toFloat()
        val dy = kotlin.math.sin(angle).toFloat()
        drawLine(
            c,
            Offset(center.x + dx * outerStart, center.y + dy * outerStart),
            Offset(center.x + dx * outerEnd, center.y + dy * outerEnd),
            size.minDimension * 0.075f,
            StrokeCap.Round
        )
    }
}

@Composable
private fun IconLeaf(m: Modifier, c: Color) = Canvas(m) {"""
        )
        check(source.contains("state.flashPulseEnabled") && source.contains("IconTorch(")) {
            "3.5.0 flash mode icon states were not generated."
        }

        source = source.replace(
            """    val fullscreenPreview: Boolean = false,\n)""",
            """    val fullscreenPreview: Boolean = false,\n    val nightShotEnabled: Boolean = false,\n    val nightShotDurationSeconds: Int = 5,\n    val zoomBarVisible: Boolean = false,\n)"""
        )
        source = source.replace(
            """    val onFullscreenPreview: () -> Unit = {},\n    val onZoomFinished: () -> Unit = {},""",
            """    val onFullscreenPreview: () -> Unit = {},\n    val onCycleNightShot: () -> Unit = {},\n    val onZoomFinished: () -> Unit = {},"""
        )
        source = source.replace("Offset(px(98f), py(24f)), Size(px(1030f), py(768f)), CornerRadius(px(76f))", "Offset(px(92f), py(24f)), Size(px(1072f), py(785f)), CornerRadius(px(72f))")
        source = source.replace("Color(0x55FFFFFF), Offset(px(10f), py(75f)), Size(px(1275f), py(715f)),\n            CornerRadius(px(60f)), style = Stroke(px(2f))", "Color(0x99C1C7CA), Offset(px(92f), py(24f)), Size(px(1072f), py(785f)),\n            CornerRadius(px(72f)), style = Stroke(px(3.5f))")
        source = source.replace("r(112f, 48f, 913f, 682f).clip(RoundedCornerShape(d(40f)))", "r(129f, 60f, 900f, 680f).clip(RoundedCornerShape(d(97f))).graphicsLayer { scaleX = 1.04f; scaleY = 1.04f }")

        // 5.3.0 draws the right chassis in the same cached Chrome background Canvas
        // as the left body, at the "đường kẻ + chân trang" anchor below. Do not
        // require a separate body(bodyRect...) composable call in this generated UI.
        check(source.contains("        // đường kẻ + chân trang")) {
            "Chrome() background Canvas anchor missing; cannot add the right control frame safely."
        }
        source = source.replace("(112f + state.afX * 913f)", "(129f + state.afX * 900f)")
        source = source.replace("(48f + state.afY * 682f)", "(60f + state.afY * 680f)")
        source = source.replace("(112f + 913f * 0.5f)", "(129f + 900f * 0.5f)")
        source = source.replace("(48f + 682f * 0.5f)", "(60f + 680f * 0.5f)")
        source = source.replace("Offset(190f * sx, centerY), Offset(947f * sx, centerY)", "Offset(150f * sx, centerY), Offset(1008f * sx, centerY)")
        source = source.replace("Offset(82f * sx, 143f * sy), Offset(104f * sx, 143f * sy)", "Offset(119f * sx, 155f * sy), Offset(145f * sx, 155f * sy)")
        source = source.replace("Offset(82f * sx, 143f * sy), Offset(82f * sx, 165f * sy)", "Offset(119f * sx, 155f * sy), Offset(119f * sx, 181f * sy)")
        source = source.replace("Offset(1085f * sx, 143f * sy), Offset(1063f * sx, 143f * sy)", "Offset(1040f * sx, 155f * sy), Offset(1014f * sx, 155f * sy)")
        source = source.replace("Offset(1085f * sx, 143f * sy), Offset(1085f * sx, 165f * sy)", "Offset(1040f * sx, 155f * sy), Offset(1040f * sx, 181f * sy)")
        source = source.replace("Offset(1085f * sx, 662f * sy), Offset(1063f * sx, 662f * sy)", "Offset(1040f * sx, 660f * sy), Offset(1014f * sx, 660f * sy)")
        source = source.replace("Offset(1085f * sx, 662f * sy), Offset(1085f * sx, 640f * sy)", "Offset(1040f * sx, 660f * sy), Offset(1040f * sx, 634f * sy)")
        // The side-key column contains exactly three tall, evenly spaced keys.
        source = source.replace("r(1028f, 110f, 84f, 80f)", "r(1068f, 80f, 100f, 180f)")
        source = source.replace("r(1028f, 210f, 84f, 133f)", "r(1068f, 274f, 100f, 180f)")
        source = source.replace("r(1028f, 377f, 84f, 164f)", "r(1068f, 468f, 100f, 180f)")
        check(
            source.contains("r(1068f, 80f, 100f, 180f)") &&
            source.contains("r(1068f, 274f, 100f, 180f)") &&
            source.contains("r(1068f, 468f, 100f, 180f)")
        ) { "5.4.0 side-key column bounds were not generated." }
        source = source.replace("drawReticle(Offset(cx, cy), u, col)", "")
        check(!hudReplacement.contains("HudText(\"AF-L\"")) {
            "AF-L badge must not be present in the 5.6.0 HUD."
        }
        check(!hudReplacement.contains("1080P/30FPS")) {
            "1080P/30FPS badge must not be present in the 5.6.0 HUD."
        }
        check(hudReplacement.contains("BatteryIcon(") && hudReplacement.contains("HudText(s.ss")) {
            "5.6.0 HUD must retain battery and per-character numeric readouts."
        }

        // Remove the three obsolete white L-shaped preview corner guides.
        source = source.replace("""            if (!state.hideOsd) {
                val m = Color(0xCCFFFFFF); val w = 2f * u
                drawLine(m, Offset(119f * sx, 155f * sy), Offset(145f * sx, 155f * sy), w)
                drawLine(m, Offset(119f * sx, 155f * sy), Offset(119f * sx, 181f * sy), w)
                drawLine(m, Offset(1040f * sx, 155f * sy), Offset(1014f * sx, 155f * sy), w)
                drawLine(m, Offset(1040f * sx, 155f * sy), Offset(1040f * sx, 181f * sy), w)
                drawLine(m, Offset(1040f * sx, 660f * sy), Offset(1014f * sx, 660f * sy), w)
                drawLine(m, Offset(1040f * sx, 660f * sy), Offset(1040f * sx, 634f * sy), w)
            }""", "")
        check(
            !source.contains("Offset(119f * sx, 155f * sy)") &&
            !source.contains("Offset(1040f * sx, 660f * sy)")
        ) { "Legacy three white preview corner guides remain in generated CameraUi." }

        source = source.replace("r(1180f, 95f, 565f, 297f)", "r(1218f, 94f, 570f, 306f)")
        source = source.replace("r(1188f, 151f, 300f, 54f)", "r(1230f, 145f, 276f, 52f)")
        source = source.replace("r(1188f, 211f, 300f, 54f)", "r(1230f, 205f, 276f, 52f)")
        source = source.replace("r(1188f, 271f, 300f, 54f)", "r(1230f, 265f, 276f, 52f)")
        source = source.replace("r(1488f, 130f, 230f, 234f)", "r(1525f, 123f, 245f, 250f)")
        source = source.replace("r(1214f, 337f, 45f, 38f)", "r(1230f, 326f, 45f, 38f)")
        source = source.replace("r(1260f, 338f, 180f, 36f)", "r(1277f, 327f, 200f, 36f)")
        source = source.replace("r(1448f, 337f, 62f, 38f)", "r(1485f, 326f, 62f, 38f)")
        source = source.replace("r(1182f, 405f, 150f, 42f)", "r(1218f, 405f, 150f, 42f)")
        source = source.replace("r(1344f, 405f, 222f, 42f)", "r(1382f, 405f, 225f, 42f)")
        source = source.replace("r(1352f, 405f, 205f, 20f)", "r(1390f, 405f, 210f, 20f)")
        source = source.replace("r(1350f, 425f, 205f, 18f)", "r(1390f, 425f, 210f, 18f)")
        source = source.replace("r(1598f, 417f, 150f, 155f)", "r(1630f, 417f, 150f, 155f)")
        source = source.replace("r(1598f, 581f, 150f, 154f)", "r(1630f, 581f, 150f, 154f)")
        source = source.replace("r(1268f, 502f, 244f, 244f)", "r(1290f, 502f, 244f, 244f)")
        source = source.replace("r(438f, 734f, 235f, 43f)", "r(508f, 748f, 235f, 43f)")
        source = source.replace("val ly = py(752f)", "val ly = py(770f)")
        source = source.replace("Offset(px(150f), ly), Offset(px(436f), ly)", "Offset(px(130f), ly), Offset(px(490f), ly)")
        source = source.replace("Offset(px(672f), ly), Offset(px(1074f), ly)", "Offset(px(760f), ly), Offset(px(1138f), ly)")
        source = source.replace("        // cột giữa\n        drawRoundRect(\n            Color(0xFF161719), Offset(px(1018f), py(96f)), Size(px(110f), py(580f)), CornerRadius(px(22f)),\n        )\n        drawRoundRect(\n            Color(0xFF2C2D30), Offset(px(1018f), py(96f)), Size(px(110f), py(580f)),\n            CornerRadius(px(22f)), style = Stroke(px(1.5f)),\n        )\n", "")
        source = source.replace(
            "        // đường kẻ + chân trang",
            """
        drawRoundRect(
            Color(0x88C3C8CA),
            Offset(px(118f), py(49f)),
            Size(px(922f), py(688f)),
            CornerRadius(px(108f)),
            style = Stroke(px(1.6f))
        )
        listOf(126f to 57f, 1032f to 57f, 126f to 744f, 1032f to 744f).forEach { (x, y) ->
            drawCircle(Color(0xFF303437), px(5.5f), Offset(px(x), py(y)))
            drawCircle(Color(0xFFB7BDC0), px(3.2f), Offset(px(x), py(y)))
            drawLine(Color(0xFF50575A), Offset(px(x - 1.8f), py(y)), Offset(px(x + 1.8f), py(y)), px(0.8f))
        }
        drawLine(Color(0x556F7C80), Offset(px(156f), py(74f)), Offset(px(1005f), py(74f)), px(1f))
        drawLine(Color(0x556F7C80), Offset(px(156f), py(726f)), Offset(px(1005f), py(726f)), px(1f))
        // 5.3.0 RIGHT CONTROL FRAME: same background Canvas as the left camera body.
        // px/py keep the frame aligned in normal and reverse landscape, independent of DPI.
        drawRoundRect(
            Color(0x12000000),
            Offset(px(1199f), py(30f)),
            Size(px(614f), py(785f)),
            CornerRadius(px(94f))
        )
        drawRoundRect(
            Color(0x1A000000),
            Offset(px(1198f), py(28f)),
            Size(px(614f), py(785f)),
            CornerRadius(px(93f))
        )
        drawRoundRect(
            Color(0x22000000),
            Offset(px(1197f), py(26f)),
            Size(px(614f), py(785f)),
            CornerRadius(px(92f))
        )
        drawRoundRect(
            Brush.verticalGradient(
                colors = listOf(Color(0xFF303133), Color(0xFF2A2A2A), Color(0xFF202123)),
                startY = py(24f),
                endY = py(809f)
            ),
            Offset(px(1196f), py(24f)),
            Size(px(614f), py(785f)),
            CornerRadius(px(90f))
        )
        drawRoundRect(
            Color(0xFF4A4A4A),
            Offset(px(1196f), py(24f)),
            Size(px(614f), py(785f)),
            CornerRadius(px(90f)),
            style = Stroke(px(5f))
        )
        drawRoundRect(
            Color(0x44FFFFFF),
            Offset(px(1200f), py(28f)),
            Size(px(606f), py(777f)),
            CornerRadius(px(86f)),
            style = Stroke(px(1.1f))
        )
        drawLine(Color(0x66FFFFFF), Offset(px(1290f), py(26f)), Offset(px(1716f), py(26f)), px(1.4f))
        drawLine(Color(0x44FFFFFF), Offset(px(1198f), py(114f)), Offset(px(1198f), py(719f)), px(1.4f))
        drawLine(Color(0x66000000), Offset(px(1290f), py(807f)), Offset(px(1716f), py(807f)), px(1.6f))
        drawLine(Color(0x77000000), Offset(px(1808f), py(114f)), Offset(px(1808f), py(719f)), px(1.6f))
        // đường kẻ + chân trang
            """.trimIndent()
        )
        check(source.contains("5.3.0 RIGHT CONTROL FRAME")) {
            "5.3.0 right control frame was not generated."
        }
        check(source.contains("Offset(px(1196f), py(24f))") &&
            source.contains("Size(px(614f), py(785f))") &&
            source.contains("CornerRadius(px(90f))")) {
            "Base right control frame geometry is incomplete before the 5.6.0 final layout pass."
        }
        source = source.replace("        // MÀN HÌNH PREVIEW", "        MetalButton(\n            r(18f, 234f, 52f, 52f),\n            d(26f),\n            if (state.nightShotEnabled) Color(0xFF315D72) else null,\n            onClick = actions.onCycleNightShot\n        ) {\n            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {\n                FujiIconGlyph(\"moon\", Modifier.size(d(22f)), if (state.nightShotEnabled) Color(0xFF9DECF4) else C.White)\n                Tx(if (state.nightShotEnabled) state.nightShotDurationSeconds.toString() + \"s\" else \"NIGHT\", fs(10f), C.White)\n            }\n        }\n        // MÀN HÌNH PREVIEW")
        source = source.replace("        BatteryIcon(Modifier.width(d(56f)).height(d(25f)), s.batteryPct, s.batteryLook)\n        Box(Modifier.width(d(30f)).height(d(27f)).border(d(1f), C.White, RoundedCornerShape(d(4f))), Alignment.Center) {", "        BatteryIcon(Modifier.width(d(56f)).height(d(25f)), s.batteryPct, s.batteryLook)\n        if (s.nightShotEnabled) {\n            FujiIconGlyph(\"moon\", Modifier.size(d(19f)), Color(0xFF9DECF4))\n            Tx(s.nightShotDurationSeconds.toString() + \"s\", fs(14f), Color(0xFF9DECF4), family = FontFamily.SansSerif)\n        }\n        Box(Modifier.width(d(30f)).height(d(27f)).border(d(1f), C.White, RoundedCornerShape(d(4f))), Alignment.Center) {")
        source = source.replace("r(184f, 608f, 330f, 32f)", "r(184f, 608f, 500f, 32f)")
        source = source.replace(
            "Box(Modifier.width(d(125f)).height(d(27f)), Alignment.CenterStart)",
            "Box(Modifier.width(d(210f)).height(d(27f)), Alignment.CenterStart)"
        )
        source = source.replace("CameraFilterRow(row.first, \"FUJIFILM: \" + row.second, state.activeFilterId == row.first, state.lightUi)", "CameraFilterRow(row.first, row.second, state.activeFilterId == row.first, state.lightUi)")
        check(source.contains("nightShotEnabled") && source.contains("onCycleNightShot") && source.contains("r(18f, 234f, 52f, 52f)")) { "4.0 Night Shot HUD key was not generated." }
        val fullscreenButton = """        MetalButton(r(18f, 172f, 52f, 52f), d(26f), onClick = actions.onFullscreenPreview) {
            Canvas(Modifier.size(d(30f))) {
                val w = size.width
                val a = w * 0.16f
                val b = w * 0.42f
                val c = w * 0.58f
                val far = w * 0.84f
                val stroke = w * 0.075f
                drawLine(C.White, Offset(a, b), Offset(a, a), stroke, StrokeCap.Round)
                drawLine(C.White, Offset(a, a), Offset(b, a), stroke, StrokeCap.Round)
                drawLine(C.White, Offset(c, a), Offset(far, a), stroke, StrokeCap.Round)
                drawLine(C.White, Offset(far, a), Offset(far, b), stroke, StrokeCap.Round)
                drawLine(C.White, Offset(a, c), Offset(a, far), stroke, StrokeCap.Round)
                drawLine(C.White, Offset(a, far), Offset(b, far), stroke, StrokeCap.Round)
                drawLine(C.White, Offset(c, far), Offset(far, far), stroke, StrokeCap.Round)
                drawLine(C.White, Offset(far, c), Offset(far, far), stroke, StrokeCap.Round)
            }
        }
"""
        check(source.contains("        // MÀN HÌNH PREVIEW")) { "Preview insertion point missing." }
        source = source.replace(
            """        // MÀN HÌNH PREVIEW""",
            fullscreenButton + """        // MÀN HÌNH PREVIEW"""
        )
        val rootOpen = """BoxWithConstraints(modifier.fillMaxSize().background(if (state.lightUi) Color(0xFFE6E6E6) else Color(0xFF080809))) {
        Chrome()"""
        check(source.contains(rootOpen)) { "Fullscreen root insertion point missing." }
        source = source.replace(
            rootOpen,
            """BoxWithConstraints(modifier.fillMaxSize().background(if (state.lightUi) Color(0xFFE6E6E6) else Color(0xFF080809))) {
        if (state.fullscreenPreview) {
            Box(Modifier.fillMaxSize().background(Color.Black)) { preview() }
            MetalButton(r(18f, 18f, 52f, 52f), d(26f), onClick = actions.onFullscreenPreview) {
                Tx("×", fs(30f), C.White)
            }
        } else {
        Chrome()"""
        )
        val uiEnd = """    }
}

// ---------------------------------------------------------------------
// 11. BẢN THỬ: gọi CameraUiDemo() để xem giao diện chạy được chưa"""
        check(source.contains(uiEnd)) { "Fullscreen branch closing point missing." }
        source = source.replace(
            uiEnd,
            """        }
    }
}

// ---------------------------------------------------------------------
// 11. BẢN THỬ: gọi CameraUiDemo() để xem giao diện chạy được chưa"""
        )
        source = source.replace(
            """        if (state.zoomBarVisible) {
            ZoomBar(
                r(402f, 115f, 385f, 25f),
                state.zoom01,
                state.zoomText,
                fs(24f),
                actions.onZoomFraction,
                actions.onZoomFinished
            )
        }
        // ô AF + 3 góc khung""",
            """        // ô AF + 3 góc khung"""
        )
        check(!source.contains("ZoomBar(\n                r(402f, 115f")) {
            "4.1 zoom bar should be absent from the camera interface."
        }
        check(source.contains("state.fullscreenPreview")) { "Fullscreen preview state was not generated." }
        check(source.contains("onFullscreenPreview: () -> Unit")) { "Fullscreen action was not generated." }
        check(source.contains("r(18f, 172f, 52f, 52f)")) { "Fullscreen button is not below timer." }
        check(!source.contains("CPU: -- | GPU: --")) { "CPU/GPU demo placeholder was not removed." }

        // Ported from CameraUi (1).kt in BaoGiaHeo/CamUI-build:
        // deterministic, seamless 256px leather grain when no real Painter is supplied.
        check(source.contains("import androidx.compose.ui.graphics.painter.Painter")) { "Leather fallback import anchor missing." }
        if (!source.contains("import androidx.compose.ui.graphics.ImageBitmap")) {
            source = source.replace(
                "import androidx.compose.ui.graphics.painter.Painter",
                "import androidx.compose.ui.graphics.ImageBitmap\nimport androidx.compose.ui.graphics.painter.Painter"
            )
        }
        source = source.replace("import androidx.compose.ui.graphics.painter.Painter", """import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.runtime.produceState
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext""")
        val oldLeather = """@Composable
private fun BoxWithConstraintsScope.Leather(leather: Painter?, lightUi: Boolean) {
    val shape = RoundedCornerShape(d(60f))
    Box(r(1218f, 94f, 570f, 306f).clip(shape).border(1.dp, Color(0x33FFFFFF), shape)) {
        if (leather != null && !lightUi) {
            Image(leather, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Box(
                Modifier.fillMaxSize().background(
                    if (lightUi) Brush.verticalGradient(listOf(Color(0xFFE4E4E4), Color(0xFFB9B9B9)))
                    else Brush.verticalGradient(listOf(Color(0xFF1D1D1E), Color(0xFF0D0D0E)))
                )
            )
        }
        if (!lightUi) Box(Modifier.fillMaxSize().background(Color(0x59000000)))
    }
}"""
        check(source.contains(oldLeather)) { "Leather panel source anchor missing; procedural texture was not applied." }
        val proceduralLeather = """/**
 * Deterministic seamless fallback leather grain. Build once on Dispatchers.Default;
 * the UI only reuses the resulting tile, never regenerating pixels per frame.
 */
private fun buildLeatherTile(n: Int = 256): ImageBitmap {
    val cells = 14
    val cellSize = n.toFloat() / cells
    val random = java.util.Random(20261129L)
    val featureX = FloatArray(cells * cells) { random.nextFloat() }
    val featureY = FloatArray(cells * cells) { random.nextFloat() }
    val pixels = IntArray(n * n)
    for (y in 0 until n) {
        for (x in 0 until n) {
            val gridX = (x / cellSize).toInt()
            val gridY = (y / cellSize).toInt()
            var nearest = Float.MAX_VALUE
            var secondNearest = Float.MAX_VALUE
            for (offsetY in -1..1) {
                for (offsetX in -1..1) {
                    val wrappedX = ((gridX + offsetX) % cells + cells) % cells
                    val wrappedY = ((gridY + offsetY) % cells + cells) % cells
                    val index = wrappedY * cells + wrappedX
                    val dx = (gridX + offsetX + featureX[index]) * cellSize - x
                    val dy = (gridY + offsetY + featureY[index]) * cellSize - y
                    val distance = kotlin.math.sqrt(dx * dx + dy * dy)
                    if (distance < nearest) {
                        secondNearest = nearest
                        nearest = distance
                    } else if (distance < secondNearest) {
                        secondNearest = distance
                    }
                }
            }
            val edge = ((secondNearest - nearest) / cellSize).coerceIn(0f, 1f)
            val groove = 1f - kotlin.math.min(1f, edge / 0.22f)
            val dome = 1f - (nearest / (cellSize * 0.75f)).coerceIn(0f, 1f)
            val hash = (x * 73856093) xor (y * 19349663)
            val pore = if ((hash and 31) == 0) 9 else 0
            val gray = (0x25 + (dome * 15f).toInt() - (groove * 30f).toInt() - pore)
                .coerceIn(0, 255)
            pixels[y * n + x] =
                (0xFF shl 24) or (gray shl 16) or (gray shl 8) or (gray + 1).coerceAtMost(255)
        }
    }
    return android.graphics.Bitmap.createBitmap(
        pixels, n, n, android.graphics.Bitmap.Config.ARGB_8888
    ).asImageBitmap()
}

@Composable
private fun BoxWithConstraintsScope.Leather(leather: Painter?, lightUi: Boolean) {
    val shape = RoundedCornerShape(d(60f))
    val fallbackTile by produceState<ImageBitmap?>(null) {
        value = withContext(Dispatchers.Default) { buildLeatherTile() }
    }
    Box(
        r(1218f, 94f, 570f, 306f)
            .clip(shape)
            .drawWithCache {
                val vignette = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.Black.copy(alpha = if (lightUi) 0f else 0.14f)
                    ),
                    center = Offset(size.width * 0.50f, size.height * 0.46f),
                    radius = size.maxDimension * 0.78f
                )
                onDrawWithContent {
                    drawContent()
                    drawRect(vignette)
                    drawLine(
                        Color.White.copy(alpha = 0.11f),
                        Offset(18f, 1f),
                        Offset(size.width - 18f, 1f),
                        1.1f
                    )
                    drawLine(
                        Color.Black.copy(alpha = 0.22f),
                        Offset(18f, size.height - 1f),
                        Offset(size.width - 18f, size.height - 1f),
                        1.2f
                    )
                }
            }
            .border(1.dp, Color(0x33FFFFFF), shape)
    ) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(
                        if (lightUi) Color(0xFFE8EAEB) else Color(0xFF1D1D1E),
                        if (lightUi) Color(0xFFD1D5D7) else Color(0xFF151617),
                        if (lightUi) Color(0xFFB9BEC1) else Color(0xFF0D0D0E)
                    )
                )
            )
        )
        if (leather != null && !lightUi) {
            Image(leather, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        if (!lightUi) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.07f)))
        }
        // Real texture wins when supplied; otherwise use the generated grain above the dark layer.
        val tile = fallbackTile
        if (leather == null && tile != null && !lightUi) {
            Spacer(
                Modifier.fillMaxSize()
                    .drawWithCache {
                        val brush = ShaderBrush(
                            ImageShader(tile, TileMode.Repeated, TileMode.Repeated)
                        )
                        onDrawBehind { drawRect(brush) }
                    }
            )
        }
    }
}"""
        source = source.replace(oldLeather, proceduralLeather)
        check(source.contains("private fun buildLeatherTile(n: Int = 256)")) {
            "Procedural leather fallback helper was not generated."
        }
        check(source.contains("ImageShader(tile, TileMode.Repeated, TileMode.Repeated)")) {
            "Procedural leather fallback is not tiled seamlessly."
        }
        check(source.contains("produceState<ImageBitmap?>(null)")) {
            "Procedural leather tile must be created asynchronously and cached."
        }
        // 5.6.0 GÓI 1: one coordinate system for chassis, viewfinder, AF and right controls.
        val layoutCorrections = listOf(
            // Left body: 2576x1189 reference -> 1846x852 design canvas.
            "Offset(px(92f), py(24f)), Size(px(1072f), py(785f)), CornerRadius(px(72f))" to
                "Offset(px(102f), py(24f)), Size(px(1055f), py(789f)), CornerRadius(px(72f))",
            // Inner viewfinder bezel.
            "Offset(px(118f), py(49f)),\n    Size(px(922f), py(688f)),\n    CornerRadius(px(108f))" to
                "Offset(px(124f), py(56f)),\n    Size(px(918f), py(682f)),\n    CornerRadius(px(108f))",
            // Live image and its clipping now exactly follow the inner bezel. No arbitrary zoom.
            "r(129f, 60f, 900f, 680f).clip(RoundedCornerShape(d(97f))).graphicsLayer { scaleX = 1.04f; scaleY = 1.04f }" to
                "r(131f, 62f, 905f, 669f).clip(RoundedCornerShape(d(108f)))",
            "(129f + state.afX * 900f)" to "(131f + state.afX * 905f)",
            "(60f + state.afY * 680f)" to "(62f + state.afY * 669f)",
            "(129f + 900f * 0.5f)" to "(131f + 905f * 0.5f)",
            "(60f + 680f * 0.5f)" to "(62f + 669f * 0.5f)",
            // Right chassis frame and its edge highlights/shadows.
            "Offset(px(1199f), py(30f)),\n    Size(px(614f), py(785f))" to
                "Offset(px(1169f), py(30f)),\n    Size(px(665f), py(789f))",
            "Offset(px(1198f), py(28f)),\n    Size(px(614f), py(785f))" to
                "Offset(px(1168f), py(28f)),\n    Size(px(665f), py(789f))",
            "Offset(px(1197f), py(26f)),\n    Size(px(614f), py(785f))" to
                "Offset(px(1167f), py(26f)),\n    Size(px(665f), py(789f))",
            "Offset(px(1196f), py(24f)),\n    Size(px(614f), py(785f))" to
                "Offset(px(1166f), py(24f)),\n    Size(px(665f), py(789f))",
            "Offset(px(1200f), py(28f)),\n    Size(px(606f), py(777f))" to
                "Offset(px(1170f), py(28f)),\n    Size(px(657f), py(781f))",
            "Offset(px(1290f), py(26f)), Offset(px(1716f), py(26f))" to
                "Offset(px(1260f), py(26f)), Offset(px(1790f), py(26f))",
            "Offset(px(1198f), py(114f)), Offset(px(1198f), py(719f))" to
                "Offset(px(1168f), py(114f)), Offset(px(1168f), py(719f))",
            "Offset(px(1290f), py(807f)), Offset(px(1716f), py(807f))" to
                "Offset(px(1260f), py(811f)), Offset(px(1790f), py(811f))",
            "Offset(px(1808f), py(114f)), Offset(px(1808f), py(719f))" to
                "Offset(px(1829f), py(114f)), Offset(px(1829f), py(719f))",
            // Three side keys stay inside the left body and clear the bezel/frame.
            "r(1068f, 80f, 100f, 180f)" to "r(1052f, 82f, 90f, 115f)",
            "r(1068f, 274f, 100f, 180f)" to "r(1052f, 216f, 90f, 190f)",
            "r(1068f, 468f, 100f, 180f)" to "r(1052f, 436f, 90f, 270f)",
            // SS/ISO/K panel and its inner information window.
            "r(1218f, 94f, 570f, 306f)" to "r(1210f, 97f, 578f, 305f)",
            "r(1525f, 123f, 245f, 250f)" to "r(1535f, 132f, 214f, 241f)",
            // Model chip + Focus bar.
            "r(1218f, 405f, 150f, 42f)" to "r(1218f, 416f, 150f, 41f)",
            "r(1382f, 405f, 225f, 42f)" to "r(1382f, 416f, 225f, 41f)",
            "r(1390f, 405f, 210f, 20f)" to "r(1390f, 416f, 210f, 20f)",
            "r(1390f, 425f, 210f, 18f)" to "r(1390f, 437f, 210f, 18f)",
            // T/W and shutter: match the center, outer radius and vertical reference.
            "r(1630f, 417f, 150f, 155f)" to "r(1639f, 427f, 152f, 159f)",
            "r(1630f, 581f, 150f, 154f)" to "r(1639f, 594f, 152f, 159f)",
            "r(1290f, 502f, 244f, 244f)" to "r(1302f, 514f, 250f, 250f)"
        )
        for ((before, after) in layoutCorrections) {
            check(source.contains(before)) {
                "5.6.0 layout correction anchor is missing: ${before.take(120)}"
            }
            source = source.replace(before, after)
        }
        check(
            source.contains("r(131f, 62f, 905f, 669f)") &&
            source.contains("(131f + state.afX * 905f)") &&
            source.contains("(62f + state.afY * 669f)") &&
            source.contains("r(1052f, 82f, 90f, 115f)") &&
            source.contains("r(1052f, 216f, 90f, 190f)") &&
            source.contains("r(1052f, 436f, 90f, 270f)") &&
            source.contains("r(1302f, 514f, 250f, 250f)") &&
            !source.contains("scaleX = 1.04f; scaleY = 1.04f")
        ) {
            "5.6.0 GÓI 1 reference layout or AF geometry is incomplete."
        }


        check(
            source.contains("Offset(px(102f), py(24f))") &&
            source.contains("Size(px(1055f), py(789f))") &&
            source.contains("Offset(px(124f), py(56f))") &&
            source.contains("Size(px(918f), py(682f))") &&
            source.contains("Offset(px(1166f), py(24f))") &&
            source.contains("Size(px(665f), py(789f))")
        ) {
            "5.6.0 GÓI 1 frame/bezel bounds do not match the reference canvas."
        }

        val focusActionOld = "    val onFocusChange: (Float) -> Unit = {},"
        check(source.contains(focusActionOld)) { "CameraUiActions focus action anchor missing." }
        source = source.replace(
            focusActionOld,
            focusActionOld + "\n    val onFocusAuto: () -> Unit = {},"
        )
        val focusPanelOld = "Box(r(1503f, 418f, 346f, 48f)"
        check(source.contains(focusPanelOld)) { "Lower focus panel background anchor missing." }
        source = source.replace(
            focusPanelOld,
            "Box(r(1382f, 416f, 225f, 70f)"
        )
        val focusLabelOld = "Box(r(1512f, 418f, 328f, 20f)"
        check(source.contains(focusLabelOld)) { "Lower focus label anchor missing." }
        source = source.replace(focusLabelOld, "Box(r(1390f, 418f, 210f, 20f)")
        val focusRulerOld = "TickRuler(r(1390f, 440f, 210f, 18f), state.focus01, 16, actions.onFocusChange, actions.onFocusFinished)"
        check(source.contains(focusRulerOld)) { "Lower focus ruler anchor missing." }
        source = source.replace(
            focusRulerOld,
            """TickRuler(r(1512f, 440f, 185f, 22f), state.focus01, 16, actions.onFocusChange, actions.onFocusFinished)
        MetalButton(
            r(1450f, 462f, 90f, 28f),
            d(8f),
            Color(0xFF5DE6D9),
            onClick = actions.onFocusAuto
        ) {
            Tx("AUTO", fs(14f), C.White)
        }"""
        )
        check(source.contains("val onFocusAuto: () -> Unit = {}") &&
            source.contains("onClick = actions.onFocusAuto") &&
            source.contains("r(1559f, 466f, 90f, 28f)") &&
            source.contains("items(state.filterRows, key = { row -> row.first })") &&
            source.contains("shadowElevation = 3.dp.toPx()")
        ) {
            "5.6.0 Package 2 AUTO-focus or lazy filter list was not generated."
        }
        check(!source.contains("HudText(\"AF-L\"") && !source.contains("1080P/30FPS")) {
            "5.6.0 Package 2 HUD still contains a removed AF-L or video badge."
        }
        val target = fuji320UiGeneratedSource.asFile
        target.parentFile.mkdirs()
        target.writeText(source, Charsets.UTF_8)
    }
}
// The generated CameraUi.kt is written into the regular main/java source tree before preBuild.

val shutterAudioBase64 = layout.projectDirectory.file("src/main/assets/fuji_mechanical_shutter_31.mp3.b64")
val shutterAudioResourceDirectory = layout.projectDirectory.dir("src/main/res/raw")
val shutterAudioResource = shutterAudioResourceDirectory.file("fuji_mechanical_shutter_31.mp3")

val generateFuji310ShutterAudio = tasks.register("generateFuji310ShutterAudio") {
    inputs.file(shutterAudioBase64)
    outputs.file(shutterAudioResource)
    doLast {
        val encoded = shutterAudioBase64.asFile.readText(Charsets.US_ASCII)
        val audioBytes = Base64.getMimeDecoder().decode(encoded)
        check(audioBytes.size > 2_000 && audioBytes.copyOfRange(0, 3).contentEquals("ID3".toByteArray())) {
            "Âm thanh màn trập 3.1.0 không phải MP3 hợp lệ."
        }
        shutterAudioResource.asFile.parentFile.mkdirs()
        shutterAudioResource.asFile.writeBytes(audioBytes)
    }
}

tasks.named("preBuild").configure {
    dependsOn(generateKk7FontResource, downloadSairaFontResources, generateFuji310ShutterAudio, generateFuji320ReferenceUi)
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
        optIn.add("androidx.camera.camera2.interop.ExperimentalCamera2Interop")
    }
}

dependencies {
    implementation("com.google.mlkit:face-detection:16.1.7")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:core:1.6.1")
    androidTestImplementation("androidx.test:rules:1.6.1")
    androidTestImplementation("androidx.test.uiautomator:uiautomator:2.3.0")
    val camerax = "1.6.2"
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.window:window:1.4.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("androidx.exifinterface:exifinterface:1.3.7")
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.camera:camera-core:$camerax")
    implementation("androidx.camera:camera-camera2:$camerax")
    implementation("androidx.camera:camera-lifecycle:$camerax")
    implementation("androidx.camera:camera-view:$camerax")
    implementation("androidx.camera:camera-video:$camerax")
    implementation("androidx.camera:camera-extensions:$camerax")
}
}{state.filterCount}/${'
        check(source.contains(filterPanelOld)) { "Fuji 3.2 filter panel animation anchor not found." }
        val filterSwatchHelper = """@Composable
private fun FilterLookSwatch(id: String, selected: Boolean) {
    val key = id.lowercase()
    val colours = when {
        key.contains("acros") || key.contains("mono") || key.contains("tri_x") || key.contains("t_max") ->
            listOf(Color(0xFF17191B), Color(0xFF777B7E), Color(0xFFE7E7E4))
        key.contains("velvia") || key.contains("vivid") || key.contains("positive") || key.contains("ektar") ->
            listOf(Color(0xFFB82F4A), Color(0xFF238B76), Color(0xFFFFC34D))
        key.contains("eterna") || key.contains("s_log") || key.contains("soft_log") ->
            listOf(Color(0xFF172C42), Color(0xFF56757B), Color(0xFFB7AA91))
        key.contains("800t") || key.contains("cool") || key.contains("zeiss_cool") ->
            listOf(Color(0xFF164D78), Color(0xFF25A7B7), Color(0xFFB4A1C8))
        key.contains("gold") || key.contains("warm") || key.contains("nostalgic") ->
            listOf(Color(0xFF75432D), Color(0xFFD99A48), Color(0xFFF0D4A0))
        key.contains("portra") || key.contains("400h") || key.contains("astia") ->
            listOf(Color(0xFF805C62), Color(0xFFD29F86), Color(0xFFF0D6B4))
        key.contains("chrome") || key.contains("negative") ->
            listOf(Color(0xFF253F50), Color(0xFF68858A), Color(0xFFD2B28A))
        key.contains("bleach") || key.contains("street") || key.contains("leica") ->
            listOf(Color(0xFF202A32), Color(0xFF8A9291), Color(0xFFC5B69D))
        key.contains("agfa") ->
            listOf(Color(0xFF405D48), Color(0xFFB87956), Color(0xFFD9C4A2))
        else -> {
            val palettes = listOf(
                listOf(Color(0xFF5E778C), Color(0xFFD4AE82), Color(0xFF39454E)),
                listOf(Color(0xFFB55E4F), Color(0xFFE2B67A), Color(0xFF45343D)),
                listOf(Color(0xFF3E765F), Color(0xFFBACB92), Color(0xFF263F38)),
                listOf(Color(0xFF4E5E9B), Color(0xFFB7A0D2), Color(0xFF303A61)),
                listOf(Color(0xFF7A4B77), Color(0xFFDAA6BD), Color(0xFF452D4B)),
                listOf(Color(0xFF355F72), Color(0xFF8CC7CE), Color(0xFF243D50)),
                listOf(Color(0xFF8C7545), Color(0xFFD6CB9A), Color(0xFF4E4633)),
                listOf(Color(0xFF6E7480), Color(0xFFC0C8CD), Color(0xFF343B43))
            )
            palettes[(key.hashCode() and Int.MAX_VALUE) % palettes.size]
        }
    }
    Box(
        Modifier.size(d(54f), d(28f))
            .clip(RoundedCornerShape(d(7f)))
            .border(d(if (selected) 2f else 1f), if (selected) Color(0xFF70E5EE) else Color(0xFF8A9297), RoundedCornerShape(d(7f)))
    ) {
        Row(Modifier.fillMaxSize()) {
            colours.forEach { colour ->
                Box(Modifier.weight(1f).fillMaxHeight().background(colour))
            }
        }
        Box(Modifier.fillMaxWidth().height(d(4f)).align(Alignment.BottomCenter).background(Color(0x66808080)))
    }
}

"""
        source = source.replace("@Composable\nprivate fun CameraFilterRow(", filterSwatchHelper + "@Composable\nprivate fun CameraFilterRow(")
        source = source.replace(filterPanelOld, filterPanelNew)
        check(source.contains("private fun FilterLookSwatch(")) {
            "4.1 filter swatch helper was not generated."
        }
        check(source.contains("state.albumThumbnail")) {
            "4.1 recent-photo album slot was not generated."
        }
        source = source.replace(
            """                    state.filterRows.forEach { row ->
                        CameraFilterRow(row.first, row.second, state.activeFilterId == row.first, state.lightUi) { a.onFilterSelect(row.first) }
                    }""",
            """                    state.filterRows.forEach { row ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(9f))) {
                            FilterLookSwatch(row.first, state.activeFilterId == row.first)
                            Box(Modifier.weight(1f)) {
                                CameraFilterRow(row.first, row.second, state.activeFilterId == row.first, state.lightUi) { a.onFilterSelect(row.first) }
                            }
                        }
                    }"""
        )

        // The theme switch is in the narrow camera-body column, under Settings.
        val settingsButton = """        MetalButton(r(1028f, 377f, 84f, 164f), d(22f), onClick = actions.onSetting) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                IconMenu(Modifier.size(d(60f)), C.White)
            }
        }"""
        check(source.contains(settingsButton)) { "Fuji 3.2 Settings key anchor not found." }
        source = source.replace(settingsButton, settingsButton)
        // 3.5.0: restore the supplied leather body panel without changing camera geometry.
        source = source.replace(
            "Box(r(1180f, 95f, 565f, 297f).background(Color(0xFF87898B), RoundedCornerShape(d(42f))).border(d(2f), Color(0xFF55585A), RoundedCornerShape(d(42f))))",
            "Leather(leather, state.lightUi)"
        )
        source = source.replace(
            """                                a.onAfL()
                                a.onAeL()""",
            """                                a.onAfL()"""
        )
        source = source.replace(
            """            Tx("EV : " + String.format(Locale.US, "%.1f", s.ev), fs(21f), C.White, align = TextAlign.Start, family = FontFamily.SansSerif)""",
            """            Tx("EV : " + String.format(Locale.US, "%.1f", s.ev) + when {
                s.countdown > 0 -> "  ·  " + s.countdown + "s"
                s.timerSeconds > 0 -> "  ·  TMR " + s.timerSeconds + "s"
                else -> ""
            }, fs(21f), C.White, align = TextAlign.Start, family = FontFamily.SansSerif)"""
        )
        source = source.replace(
            """    Row(
        r(184f, 650f, 790f, 32f),""",
            """    if (s.batteryLow && s.batteryBlinkOn) {
        Box(r(184f, 580f, 155f, 23f), Alignment.CenterStart) {
            Tx("BATTERY LOW", fs(13f), C.Red, align = TextAlign.Start, family = FontFamily.SansSerif)
        }
    }
    Row(
        r(184f, 650f, 790f, 32f),"""
        )
        source = source.replace(
            """        // MÀN HÌNH PREVIEW""",
            """        MetalButton(r(18f, 110f, 52f, 52f), d(26f), if (state.timerSeconds > 0) C.Blue else null, onClick = actions.onTimerMenu) {
            Tx(if (state.timerSeconds > 0) state.timerSeconds.toString() + "s" else "TMR", fs(20f))
        }
        if (state.timerMenuVisible) {
            Row(
                Modifier.absoluteOffset(maxWidth * (78f / RW), maxHeight * (110f / RH))
                    .size(maxWidth * (300f / RW), maxHeight * (52f / RH))
                    .clip(RoundedCornerShape(d(12f)))
                    .background(Color(0xE91C252B))
                    .border(d(1.5f), Color(0xFF42D9EA), RoundedCornerShape(d(12f)))
                    .padding(d(4f)),
                horizontalArrangement = Arrangement.spacedBy(d(5f)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(3, 5, 10, 0).forEach { seconds ->
                    Box(
                        Modifier.weight(1f).fillMaxSize()
                            .clip(RoundedCornerShape(d(8f)))
                            .background(if (state.timerSeconds == seconds) Color(0xFF17616C) else Color(0xFF30383D))
                            .clickable { actions.onTimerSelect(seconds) },
                        contentAlignment = Alignment.Center
                    ) {
                        Tx(if (seconds == 0) "OFF" else seconds.toString() + "s", fs(18f), C.White)
                    }
                }
            }
        }
        // MÀN HÌNH PREVIEW"""
        )
        source = source.replace(
            """            if (!state.hideOsd) {
                val m = Color(0xCCFFFFFF); val w = 2f * u""",
            """            if (!state.hideOsd && state.levelVisible) {
                val centerX = (129f + 900f * 0.5f) * sx
                val centerY = (60f + 680f * 0.5f) * sy
                rotate(state.horizonRollDegrees, Offset(centerX, centerY)) {
                    val levelColor = if (kotlin.math.abs(state.horizonRollDegrees) <= 0.5f) C.Green else C.Yellow
                    drawLine(levelColor.copy(alpha = 0.85f), Offset(150f * sx, centerY), Offset(1008f * sx, centerY), 2.2f * u, StrokeCap.Round)
                    drawCircle(levelColor, 4f * u, Offset(centerX, centerY))
                }
            }
            if (!state.hideOsd) {
                val m = Color(0xCCFFFFFF); val w = 2f * u"""
        )
        source = source.replace(
            """        Tx("EV : " + String.format(Locale.US, "%.1f", s.ev), fs(21f), C.White, align = TextAlign.Start, family = FontFamily.SansSerif)""",
            """        Tx("EV : " + String.format(Locale.US, "%.1f", s.ev) + when {
                s.countdown > 0 -> "  ·  " + s.countdown + "s"
                s.timerSeconds > 0 -> "  ·  TMR " + s.timerSeconds + "s"
                else -> ""
            }, fs(21f), C.White, align = TextAlign.Start, family = FontFamily.SansSerif)"""
        )
        // Preserve the fully transformed source even when a generator invariant fails;
        // this is uploaded by the debug workflow so exact string anchors can be repaired.
        val diagnosticGeneratedUi = fuji320UiGeneratedSource.asFile
        diagnosticGeneratedUi.parentFile.mkdirs()
        diagnosticGeneratedUi.writeText(source, Charsets.UTF_8)

        check(source.startsWith("package com.example.camui")) {
            "Fuji 4.0 generated source lost its Kotlin package declaration."
        }
        val fuji410UiImports = listOf(
            "import androidx.compose.foundation.Image",
            "import androidx.compose.foundation.border",
            "import androidx.compose.foundation.layout.fillMaxHeight",
            "import androidx.compose.ui.draw.clip",
            "import androidx.compose.ui.layout.ContentScale",
            "import androidx.compose.ui.graphics.ImageBitmap"
        )
        fuji410UiImports.forEach { importLine ->
            if (!source.contains(importLine)) {
                source = source.replace(
                    "package com.example.camui",
                    "package com.example.camui\n" + importLine
                )
            }
        }
        check(source.contains("Leather(leather, state.lightUi)")) {
            "Fuji 4.0 right control panel did not receive its Leather background."
        }
        check(source.contains("state.timerMenuVisible")) {
            "Fuji 4.0 timer menu was not inserted into CameraUi."
        }
        check(source.contains("BATTERY LOW")) {
            "Fuji 4.0 battery warning HUD was not inserted into CameraUi."
        }
        source = source.replace(
            """    val batteryBlinkOn: Boolean = true,
)""",
            """    val batteryBlinkOn: Boolean = true,
    val albumThumbnail: ImageBitmap? = null,
    val isProcessing: Boolean = false,
)"""
        )
        check(source.contains("state.horizonRollDegrees")) {
            "Fuji 4.0 horizon level overlay was not inserted into CameraUi."
        }
        check(!source.contains("a.onAeL()")) {
            "Fuji 4.0 preview long-press still invokes the old AE lock callback."
        }
        source = source.replace(
            """    val afState: AfState = AfState.IDLE,
)""",
            """    val afState: AfState = AfState.IDLE,
    val timerSeconds: Int = 0,
    val timerMenuVisible: Boolean = false,
    val countdown: Int = 0,
    val levelVisible: Boolean = false,
    val horizonRollDegrees: Float = 0f,
    val batteryLow: Boolean = false,
    val batteryBlinkOn: Boolean = true,
    val albumThumbnail: ImageBitmap? = null,
    val isProcessing: Boolean = false,
    val zoomBarVisible: Boolean = false,
    val fullscreenPreview: Boolean = false,
    val nightShotEnabled: Boolean = false,
    val nightShotDurationSeconds: Int = 5,
)"""
        )
        check(source.contains("val albumThumbnail: ImageBitmap? = null")) {
            "4.1 recent-photo thumbnail state was not added to camera UI state."
        }
        check(source.contains("val isProcessing: Boolean = false")) {
            "4.1 processing status was not added to camera UI state."
        }
        check(source.contains("val zoomBarVisible: Boolean = false")) {
            "4.0 zoomBarVisible state field was not generated."
        }
        check(source.windowed("val zoomBarVisible: Boolean = false".length)
            .count { it == "val zoomBarVisible: Boolean = false" } == 1) {
            "CameraUi must contain exactly one zoomBarVisible state field."
        }
        check(source.contains("val fullscreenPreview: Boolean = false")) {
            "4.0 fullscreen preview state field was not generated."
        }
        check(source.contains("val nightShotEnabled: Boolean = false")) {
            "4.0 Night Shot enabled state field was not generated."
        }
        check(source.contains("val nightShotDurationSeconds: Int = 5")) {
            "4.0 Night Shot duration state field was not generated."
        }
        source = source.replace(
            """    val onKelvinFraction: (Float) -> Unit = {},
    val onZoomFinished: () -> Unit = {},""",
            """    val onKelvinFraction: (Float) -> Unit = {},
    val onShutterAuto: () -> Unit = {},
    val onIsoAuto: () -> Unit = {},
    val onKelvinAuto: () -> Unit = {},
    val onTimerMenu: () -> Unit = {},
    val onTimerSelect: (Int) -> Unit = {},
    val onZoomFinished: () -> Unit = {},"""
        )
        source = source.replace(
            """    onChange: (Float) -> Unit,
    onFinished: () -> Unit = {},
) {
    val current by rememberUpdatedState(onChange)
    var trackWidth by remember { mutableStateOf(1f) }""",
            """    onChange: (Float) -> Unit,
    onFinished: () -> Unit = {},
    onAuto: () -> Unit = {},
) {
    val current by rememberUpdatedState(onChange)
    var trackWidth by remember { mutableStateOf(1f) }
    var dragFraction by remember { mutableStateOf(fraction.coerceIn(0f, 1f)) }
    var isDragging by remember { mutableStateOf(false) }"""
        )
        source = source.replace(
            """                .pointerInput(Unit) {
                    detectHorizontalDragGestures(onDragEnd = onFinished, onDragCancel = onFinished) { change, _ ->
                        change.consume()
                        current((change.position.x / trackWidth).coerceIn(0f, 1f))
                    }
                }
                .pointerInput(Unit) { detectTapGestures { current((it.x / trackWidth).coerceIn(0f, 1f)); onFinished() } },""",
            """                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { start ->
                            isDragging = true
                            dragFraction = (start.x / trackWidth).coerceIn(0f, 1f)
                            current(dragFraction)
                        },
                        onDragEnd = { isDragging = false; onFinished() },
                        onDragCancel = { isDragging = false; onFinished() }
                    ) { change, _ ->
                        change.consume()
                        dragFraction = (change.position.x / trackWidth).coerceIn(0f, 1f)
                        current(dragFraction)
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures {
                        val selected = (it.x / trackWidth).coerceIn(0f, 1f)
                        dragFraction = selected
                        current(selected)
                        onFinished()
                    }
                },"""
        )
        source = source.replace(
            """drawCircle(Color.White, size.height * 0.43f, Offset(size.width * fraction.coerceIn(0f, 1f), cy))""",
            """drawCircle(Color.White, size.height * 0.43f, Offset(size.width * (if (isDragging) dragFraction else fraction).coerceIn(0f, 1f), cy))"""
        )
        source = source.replace(
            """        Box(Modifier.width(d(72f)), Alignment.CenterStart) { Tx(rightText, fs(18f), Color.White, align = TextAlign.Start) }""",
            """        Box(Modifier.width(d(66f)), Alignment.CenterEnd) {
            Tx(if (valueText == "AUTO" || valueText == "ISO AUTO") "--" else valueText, fs(14f), Color.White, align = TextAlign.End)
        }
        Box(
            Modifier.width(d(57f)).height(d(30f))
                .clip(RoundedCornerShape(d(9f)))
                .background(Color(0xFF26343A))
                .border(d(1f), Color(0xFF55DCE8), RoundedCornerShape(d(9f)))
                .clickable(onClick = onAuto),
            Alignment.Center
        ) { Tx(rightText, fs(14f), Color(0xFF7CF4F4)) }"""
        )
        source = source.replace(
            """            r(1188f, 151f, 300f, 54f), "SS", state.ss, state.shutter01, "AUTO", actions.onShutterFraction, actions.onSensorFinished
        )""",
            """            r(1188f, 151f, 300f, 54f), "SS", state.ss, state.shutter01, "AUTO", actions.onShutterFraction, actions.onSensorFinished,
            onAuto = actions.onShutterAuto
        )"""
        )
        source = source.replace(
            """            r(1188f, 211f, 300f, 54f), "ISO", state.iso, state.iso01, "AUTO", actions.onIsoFraction, actions.onSensorFinished
        )""",
            """            r(1188f, 211f, 300f, 54f), "ISO", state.iso, state.iso01, "AUTO", actions.onIsoFraction, actions.onSensorFinished,
            onAuto = actions.onIsoAuto
        )"""
        )
        source = source.replace(
            """            r(1188f, 271f, 300f, 54f), "K", state.kelvin, state.kelvin01, "AUTO", actions.onKelvinFraction, actions.onSensorFinished
        )""",
            """            r(1188f, 271f, 300f, 54f), "K", state.kelvin, state.kelvin01, "AUTO", actions.onKelvinFraction, actions.onSensorFinished,
            onAuto = actions.onKelvinAuto
        )"""
        )
        check(source.contains("val timerSeconds: Int = 0")) { "Camera timer state generation failed." }
        check(source.contains("onKelvinAuto")) { "Auto WB action generation failed." }
        check(source.contains("onAuto = actions.onShutterAuto")) { "SS Auto control not wired." }
        check(source.contains("isDragging) dragFraction")) { "Slider thumb tracking missing." }
        source = source.replace(
            """    val onAfL: () -> Unit = {},""",
            """    val onAfL: (Float, Float) -> Unit = { _, _ -> },"""
        )
        source = source.replace(
            """                            onLongPress = {
                                a.onAfL()
                            }""",
            """                            onLongPress = { point ->
                                a.onAfL(
                                    (point.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                                    (point.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                )
                            }"""
        )
        source = source.replace(
            """onClick = a.onAfL""",
            """onClick = { a.onAfL(0.5f, 0.5f) }"""
        )
        source = source.replace(
            """            onAfL = { s = s.copy(afLocked = !s.afLocked) },""",
            """            onAfL = { _, _ -> s = s.copy(afLocked = !s.afLocked) },"""
        )
        check(source.contains("val onAfL: (Float, Float) -> Unit")) { "AF-L touch coordinate callback not generated." }
        check(source.contains("point.x / size.width")) { "AF-L long press point not forwarded." }
        check(source.startsWith("package com.example.camui")) {
            "Fuji 3.2 reference UI archive has an invalid Kotlin package."
        }

        // 3.5.0 follow-up: add clean preview fullscreen and remove demo telemetry placeholders.
        source = source.replace(
            """    val batteryBlinkOn: Boolean = true,
)""",
            """    val batteryBlinkOn: Boolean = true,
    val fullscreenPreview: Boolean = false,
    val nightShotEnabled: Boolean = false,
    val nightShotDurationSeconds: Int = 5,
)"""
        )
        source = source.replace(
            """    val onTimerSelect: (Int) -> Unit = {},
    val onZoomFinished: () -> Unit = {},""",
            """    val onTimerSelect: (Int) -> Unit = {},
    val onFullscreenPreview: () -> Unit = {},
    val onCycleNightShot: () -> Unit = {},
    val onZoomFinished: () -> Unit = {},"""
        )
        source = source.replace(
            """val cameraSummary: List<String> = listOf("Template: 29°C", "CPU: -- | GPU: --", "1080P", "30FPS"),""",
            """val cameraSummary: List<String> = listOf("1080P", "30FPS"),"""
        )

        source = source.replace(
            """val lunaSummary: String = "LunaDream 3.0 · 180 MP",""",
            """val lunaSummary: String = "Original","""
        )
        source = source.replace(
            """Tx("LUNADREAM ${'$'}{state.lunaLabel ?: "3.0"}", fs(20f))""",
            """Tx(if (state.lunaLabel == null) "ORIGINAL" else "LUNADREAM ${'$'}{state.lunaLabel}", fs(20f))"""
        )
        check(source.contains("""if (state.lunaLabel == null) "ORIGINAL" """.trimEnd())) {
            "3.5.0 Original camera mode label missing."
        }

        source = source.replace(
            """    val torchEnabled: Boolean = false,""",
            """    val torchEnabled: Boolean = false,
    val flashPulseEnabled: Boolean = false,"""
        )
        val flashButtonOld = """        MetalButton(r(18f, 48f, 52f, 52f), d(26f), if (state.torchEnabled) C.Yellow else null, onClick = actions.onFlash) {
            IconFlash(Modifier.size(d(30f)), if (state.torchEnabled) C.Yellow else if (state.lightUi) Color.Black else Color.White)
        }"""
        val flashButtonNew = """        MetalButton(
            r(18f, 48f, 52f, 52f),
            d(26f),
            when {
                state.torchEnabled -> C.Yellow
                state.flashPulseEnabled -> Color(0xFF48C7F0)
                else -> null
            },
            onClick = actions.onFlash
        ) {
            if (state.torchEnabled) {
                IconTorch(Modifier.size(d(30f)), C.Yellow)
            } else {
                IconFlash(
                    Modifier.size(d(30f)),
                    if (state.flashPulseEnabled) Color(0xFF48C7F0)
                    else if (state.lightUi) Color.Black else Color.White
                )
            }
        }"""
        check(source.contains(flashButtonOld)) { "3.5.0 flash button template missing." }
        source = source.replace(flashButtonOld, flashButtonNew)
        source = source.replace(
            """@Composable
private fun IconLeaf(m: Modifier, c: Color) = Canvas(m) {""",
            """@Composable
private fun IconTorch(m: Modifier, c: Color) = Canvas(m) {
    val center = Offset(size.width * 0.5f, size.height * 0.5f)
    val inner = size.minDimension * 0.16f
    val outerStart = size.minDimension * 0.29f
    val outerEnd = size.minDimension * 0.43f
    drawCircle(c, inner, center)
    for (i in 0..7) {
        val angle = i * Math.PI / 4.0
        val dx = kotlin.math.cos(angle).toFloat()
        val dy = kotlin.math.sin(angle).toFloat()
        drawLine(
            c,
            Offset(center.x + dx * outerStart, center.y + dy * outerStart),
            Offset(center.x + dx * outerEnd, center.y + dy * outerEnd),
            size.minDimension * 0.075f,
            StrokeCap.Round
        )
    }
}

@Composable
private fun IconLeaf(m: Modifier, c: Color) = Canvas(m) {"""
        )
        check(source.contains("state.flashPulseEnabled") && source.contains("IconTorch(")) {
            "3.5.0 flash mode icon states were not generated."
        }

        source = source.replace(
            """    val fullscreenPreview: Boolean = false,\n)""",
            """    val fullscreenPreview: Boolean = false,\n    val nightShotEnabled: Boolean = false,\n    val nightShotDurationSeconds: Int = 5,\n    val zoomBarVisible: Boolean = false,\n)"""
        )
        source = source.replace(
            """    val onFullscreenPreview: () -> Unit = {},\n    val onZoomFinished: () -> Unit = {},""",
            """    val onFullscreenPreview: () -> Unit = {},\n    val onCycleNightShot: () -> Unit = {},\n    val onZoomFinished: () -> Unit = {},"""
        )
        source = source.replace("Offset(px(98f), py(24f)), Size(px(1030f), py(768f)), CornerRadius(px(76f))", "Offset(px(92f), py(24f)), Size(px(1072f), py(785f)), CornerRadius(px(72f))")
        source = source.replace("Color(0x55FFFFFF), Offset(px(10f), py(75f)), Size(px(1275f), py(715f)),\n            CornerRadius(px(60f)), style = Stroke(px(2f))", "Color(0x99C1C7CA), Offset(px(92f), py(24f)), Size(px(1072f), py(785f)),\n            CornerRadius(px(72f)), style = Stroke(px(3.5f))")
        source = source.replace("r(112f, 48f, 913f, 682f).clip(RoundedCornerShape(d(40f)))", "r(129f, 60f, 900f, 680f).clip(RoundedCornerShape(d(97f))).graphicsLayer { scaleX = 1.04f; scaleY = 1.04f }")

        // 5.3.0 draws the right chassis in the same cached Chrome background Canvas
        // as the left body, at the "đường kẻ + chân trang" anchor below. Do not
        // require a separate body(bodyRect...) composable call in this generated UI.
        check(source.contains("        // đường kẻ + chân trang")) {
            "Chrome() background Canvas anchor missing; cannot add the right control frame safely."
        }
        source = source.replace("(112f + state.afX * 913f)", "(129f + state.afX * 900f)")
        source = source.replace("(48f + state.afY * 682f)", "(60f + state.afY * 680f)")
        source = source.replace("(112f + 913f * 0.5f)", "(129f + 900f * 0.5f)")
        source = source.replace("(48f + 682f * 0.5f)", "(60f + 680f * 0.5f)")
        source = source.replace("Offset(190f * sx, centerY), Offset(947f * sx, centerY)", "Offset(150f * sx, centerY), Offset(1008f * sx, centerY)")
        source = source.replace("Offset(82f * sx, 143f * sy), Offset(104f * sx, 143f * sy)", "Offset(119f * sx, 155f * sy), Offset(145f * sx, 155f * sy)")
        source = source.replace("Offset(82f * sx, 143f * sy), Offset(82f * sx, 165f * sy)", "Offset(119f * sx, 155f * sy), Offset(119f * sx, 181f * sy)")
        source = source.replace("Offset(1085f * sx, 143f * sy), Offset(1063f * sx, 143f * sy)", "Offset(1040f * sx, 155f * sy), Offset(1014f * sx, 155f * sy)")
        source = source.replace("Offset(1085f * sx, 143f * sy), Offset(1085f * sx, 165f * sy)", "Offset(1040f * sx, 155f * sy), Offset(1040f * sx, 181f * sy)")
        source = source.replace("Offset(1085f * sx, 662f * sy), Offset(1063f * sx, 662f * sy)", "Offset(1040f * sx, 660f * sy), Offset(1014f * sx, 660f * sy)")
        source = source.replace("Offset(1085f * sx, 662f * sy), Offset(1085f * sx, 640f * sy)", "Offset(1040f * sx, 660f * sy), Offset(1040f * sx, 634f * sy)")
        // The side-key column contains exactly three tall, evenly spaced keys.
        source = source.replace("r(1028f, 110f, 84f, 80f)", "r(1068f, 80f, 100f, 180f)")
        source = source.replace("r(1028f, 210f, 84f, 133f)", "r(1068f, 274f, 100f, 180f)")
        source = source.replace("r(1028f, 377f, 84f, 164f)", "r(1068f, 468f, 100f, 180f)")
        check(
            source.contains("r(1068f, 80f, 100f, 180f)") &&
            source.contains("r(1068f, 274f, 100f, 180f)") &&
            source.contains("r(1068f, 468f, 100f, 180f)")
        ) { "5.4.0 side-key column bounds were not generated." }
        source = source.replace("drawReticle(Offset(cx, cy), u, col)", "")
        check(!hudReplacement.contains("HudText(\"AF-L\"")) {
            "AF-L badge must not be present in the 5.6.0 HUD."
        }
        check(!hudReplacement.contains("1080P/30FPS")) {
            "1080P/30FPS badge must not be present in the 5.6.0 HUD."
        }
        check(hudReplacement.contains("BatteryIcon(") && hudReplacement.contains("HudText(s.ss")) {
            "5.6.0 HUD must retain battery and per-character numeric readouts."
        }

        // Remove the three obsolete white L-shaped preview corner guides.
        source = source.replace("""            if (!state.hideOsd) {
                val m = Color(0xCCFFFFFF); val w = 2f * u
                drawLine(m, Offset(119f * sx, 155f * sy), Offset(145f * sx, 155f * sy), w)
                drawLine(m, Offset(119f * sx, 155f * sy), Offset(119f * sx, 181f * sy), w)
                drawLine(m, Offset(1040f * sx, 155f * sy), Offset(1014f * sx, 155f * sy), w)
                drawLine(m, Offset(1040f * sx, 155f * sy), Offset(1040f * sx, 181f * sy), w)
                drawLine(m, Offset(1040f * sx, 660f * sy), Offset(1014f * sx, 660f * sy), w)
                drawLine(m, Offset(1040f * sx, 660f * sy), Offset(1040f * sx, 634f * sy), w)
            }""", "")
        check(
            !source.contains("Offset(119f * sx, 155f * sy)") &&
            !source.contains("Offset(1040f * sx, 660f * sy)")
        ) { "Legacy three white preview corner guides remain in generated CameraUi." }

        source = source.replace("r(1180f, 95f, 565f, 297f)", "r(1218f, 94f, 570f, 306f)")
        source = source.replace("r(1188f, 151f, 300f, 54f)", "r(1230f, 145f, 276f, 52f)")
        source = source.replace("r(1188f, 211f, 300f, 54f)", "r(1230f, 205f, 276f, 52f)")
        source = source.replace("r(1188f, 271f, 300f, 54f)", "r(1230f, 265f, 276f, 52f)")
        source = source.replace("r(1488f, 130f, 230f, 234f)", "r(1525f, 123f, 245f, 250f)")
        source = source.replace("r(1214f, 337f, 45f, 38f)", "r(1230f, 326f, 45f, 38f)")
        source = source.replace("r(1260f, 338f, 180f, 36f)", "r(1277f, 327f, 200f, 36f)")
        source = source.replace("r(1448f, 337f, 62f, 38f)", "r(1485f, 326f, 62f, 38f)")
        source = source.replace("r(1182f, 405f, 150f, 42f)", "r(1218f, 405f, 150f, 42f)")
        source = source.replace("r(1344f, 405f, 222f, 42f)", "r(1382f, 405f, 225f, 42f)")
        source = source.replace("r(1352f, 405f, 205f, 20f)", "r(1390f, 405f, 210f, 20f)")
        source = source.replace("r(1350f, 425f, 205f, 18f)", "r(1390f, 425f, 210f, 18f)")
        source = source.replace("r(1598f, 417f, 150f, 155f)", "r(1630f, 417f, 150f, 155f)")
        source = source.replace("r(1598f, 581f, 150f, 154f)", "r(1630f, 581f, 150f, 154f)")
        source = source.replace("r(1268f, 502f, 244f, 244f)", "r(1290f, 502f, 244f, 244f)")
        source = source.replace("r(438f, 734f, 235f, 43f)", "r(508f, 748f, 235f, 43f)")
        source = source.replace("val ly = py(752f)", "val ly = py(770f)")
        source = source.replace("Offset(px(150f), ly), Offset(px(436f), ly)", "Offset(px(130f), ly), Offset(px(490f), ly)")
        source = source.replace("Offset(px(672f), ly), Offset(px(1074f), ly)", "Offset(px(760f), ly), Offset(px(1138f), ly)")
        source = source.replace("        // cột giữa\n        drawRoundRect(\n            Color(0xFF161719), Offset(px(1018f), py(96f)), Size(px(110f), py(580f)), CornerRadius(px(22f)),\n        )\n        drawRoundRect(\n            Color(0xFF2C2D30), Offset(px(1018f), py(96f)), Size(px(110f), py(580f)),\n            CornerRadius(px(22f)), style = Stroke(px(1.5f)),\n        )\n", "")
        source = source.replace(
            "        // đường kẻ + chân trang",
            """
        drawRoundRect(
            Color(0x88C3C8CA),
            Offset(px(118f), py(49f)),
            Size(px(922f), py(688f)),
            CornerRadius(px(108f)),
            style = Stroke(px(1.6f))
        )
        listOf(126f to 57f, 1032f to 57f, 126f to 744f, 1032f to 744f).forEach { (x, y) ->
            drawCircle(Color(0xFF303437), px(5.5f), Offset(px(x), py(y)))
            drawCircle(Color(0xFFB7BDC0), px(3.2f), Offset(px(x), py(y)))
            drawLine(Color(0xFF50575A), Offset(px(x - 1.8f), py(y)), Offset(px(x + 1.8f), py(y)), px(0.8f))
        }
        drawLine(Color(0x556F7C80), Offset(px(156f), py(74f)), Offset(px(1005f), py(74f)), px(1f))
        drawLine(Color(0x556F7C80), Offset(px(156f), py(726f)), Offset(px(1005f), py(726f)), px(1f))
        // 5.3.0 RIGHT CONTROL FRAME: same background Canvas as the left camera body.
        // px/py keep the frame aligned in normal and reverse landscape, independent of DPI.
        drawRoundRect(
            Color(0x12000000),
            Offset(px(1199f), py(30f)),
            Size(px(614f), py(785f)),
            CornerRadius(px(94f))
        )
        drawRoundRect(
            Color(0x1A000000),
            Offset(px(1198f), py(28f)),
            Size(px(614f), py(785f)),
            CornerRadius(px(93f))
        )
        drawRoundRect(
            Color(0x22000000),
            Offset(px(1197f), py(26f)),
            Size(px(614f), py(785f)),
            CornerRadius(px(92f))
        )
        drawRoundRect(
            Brush.verticalGradient(
                colors = listOf(Color(0xFF303133), Color(0xFF2A2A2A), Color(0xFF202123)),
                startY = py(24f),
                endY = py(809f)
            ),
            Offset(px(1196f), py(24f)),
            Size(px(614f), py(785f)),
            CornerRadius(px(90f))
        )
        drawRoundRect(
            Color(0xFF4A4A4A),
            Offset(px(1196f), py(24f)),
            Size(px(614f), py(785f)),
            CornerRadius(px(90f)),
            style = Stroke(px(5f))
        )
        drawRoundRect(
            Color(0x44FFFFFF),
            Offset(px(1200f), py(28f)),
            Size(px(606f), py(777f)),
            CornerRadius(px(86f)),
            style = Stroke(px(1.1f))
        )
        drawLine(Color(0x66FFFFFF), Offset(px(1290f), py(26f)), Offset(px(1716f), py(26f)), px(1.4f))
        drawLine(Color(0x44FFFFFF), Offset(px(1198f), py(114f)), Offset(px(1198f), py(719f)), px(1.4f))
        drawLine(Color(0x66000000), Offset(px(1290f), py(807f)), Offset(px(1716f), py(807f)), px(1.6f))
        drawLine(Color(0x77000000), Offset(px(1808f), py(114f)), Offset(px(1808f), py(719f)), px(1.6f))
        // đường kẻ + chân trang
            """.trimIndent()
        )
        check(source.contains("5.3.0 RIGHT CONTROL FRAME")) {
            "5.3.0 right control frame was not generated."
        }
        check(source.contains("Offset(px(1196f), py(24f))") &&
            source.contains("Size(px(614f), py(785f))") &&
            source.contains("CornerRadius(px(90f))")) {
            "Base right control frame geometry is incomplete before the 5.6.0 final layout pass."
        }
        source = source.replace("        // MÀN HÌNH PREVIEW", "        MetalButton(\n            r(18f, 234f, 52f, 52f),\n            d(26f),\n            if (state.nightShotEnabled) Color(0xFF315D72) else null,\n            onClick = actions.onCycleNightShot\n        ) {\n            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {\n                FujiIconGlyph(\"moon\", Modifier.size(d(22f)), if (state.nightShotEnabled) Color(0xFF9DECF4) else C.White)\n                Tx(if (state.nightShotEnabled) state.nightShotDurationSeconds.toString() + \"s\" else \"NIGHT\", fs(10f), C.White)\n            }\n        }\n        // MÀN HÌNH PREVIEW")
        source = source.replace("        BatteryIcon(Modifier.width(d(56f)).height(d(25f)), s.batteryPct, s.batteryLook)\n        Box(Modifier.width(d(30f)).height(d(27f)).border(d(1f), C.White, RoundedCornerShape(d(4f))), Alignment.Center) {", "        BatteryIcon(Modifier.width(d(56f)).height(d(25f)), s.batteryPct, s.batteryLook)\n        if (s.nightShotEnabled) {\n            FujiIconGlyph(\"moon\", Modifier.size(d(19f)), Color(0xFF9DECF4))\n            Tx(s.nightShotDurationSeconds.toString() + \"s\", fs(14f), Color(0xFF9DECF4), family = FontFamily.SansSerif)\n        }\n        Box(Modifier.width(d(30f)).height(d(27f)).border(d(1f), C.White, RoundedCornerShape(d(4f))), Alignment.Center) {")
        source = source.replace("r(184f, 608f, 330f, 32f)", "r(184f, 608f, 500f, 32f)")
        source = source.replace(
            "Box(Modifier.width(d(125f)).height(d(27f)), Alignment.CenterStart)",
            "Box(Modifier.width(d(210f)).height(d(27f)), Alignment.CenterStart)"
        )
        source = source.replace("CameraFilterRow(row.first, \"FUJIFILM: \" + row.second, state.activeFilterId == row.first, state.lightUi)", "CameraFilterRow(row.first, row.second, state.activeFilterId == row.first, state.lightUi)")
        check(source.contains("nightShotEnabled") && source.contains("onCycleNightShot") && source.contains("r(18f, 234f, 52f, 52f)")) { "4.0 Night Shot HUD key was not generated." }
        val fullscreenButton = """        MetalButton(r(18f, 172f, 52f, 52f), d(26f), onClick = actions.onFullscreenPreview) {
            Canvas(Modifier.size(d(30f))) {
                val w = size.width
                val a = w * 0.16f
                val b = w * 0.42f
                val c = w * 0.58f
                val far = w * 0.84f
                val stroke = w * 0.075f
                drawLine(C.White, Offset(a, b), Offset(a, a), stroke, StrokeCap.Round)
                drawLine(C.White, Offset(a, a), Offset(b, a), stroke, StrokeCap.Round)
                drawLine(C.White, Offset(c, a), Offset(far, a), stroke, StrokeCap.Round)
                drawLine(C.White, Offset(far, a), Offset(far, b), stroke, StrokeCap.Round)
                drawLine(C.White, Offset(a, c), Offset(a, far), stroke, StrokeCap.Round)
                drawLine(C.White, Offset(a, far), Offset(b, far), stroke, StrokeCap.Round)
                drawLine(C.White, Offset(c, far), Offset(far, far), stroke, StrokeCap.Round)
                drawLine(C.White, Offset(far, c), Offset(far, far), stroke, StrokeCap.Round)
            }
        }
"""
        check(source.contains("        // MÀN HÌNH PREVIEW")) { "Preview insertion point missing." }
        source = source.replace(
            """        // MÀN HÌNH PREVIEW""",
            fullscreenButton + """        // MÀN HÌNH PREVIEW"""
        )
        val rootOpen = """BoxWithConstraints(modifier.fillMaxSize().background(if (state.lightUi) Color(0xFFE6E6E6) else Color(0xFF080809))) {
        Chrome()"""
        check(source.contains(rootOpen)) { "Fullscreen root insertion point missing." }
        source = source.replace(
            rootOpen,
            """BoxWithConstraints(modifier.fillMaxSize().background(if (state.lightUi) Color(0xFFE6E6E6) else Color(0xFF080809))) {
        if (state.fullscreenPreview) {
            Box(Modifier.fillMaxSize().background(Color.Black)) { preview() }
            MetalButton(r(18f, 18f, 52f, 52f), d(26f), onClick = actions.onFullscreenPreview) {
                Tx("×", fs(30f), C.White)
            }
        } else {
        Chrome()"""
        )
        val uiEnd = """    }
}

// ---------------------------------------------------------------------
// 11. BẢN THỬ: gọi CameraUiDemo() để xem giao diện chạy được chưa"""
        check(source.contains(uiEnd)) { "Fullscreen branch closing point missing." }
        source = source.replace(
            uiEnd,
            """        }
    }
}

// ---------------------------------------------------------------------
// 11. BẢN THỬ: gọi CameraUiDemo() để xem giao diện chạy được chưa"""
        )
        source = source.replace(
            """        if (state.zoomBarVisible) {
            ZoomBar(
                r(402f, 115f, 385f, 25f),
                state.zoom01,
                state.zoomText,
                fs(24f),
                actions.onZoomFraction,
                actions.onZoomFinished
            )
        }
        // ô AF + 3 góc khung""",
            """        // ô AF + 3 góc khung"""
        )
        check(!source.contains("ZoomBar(\n                r(402f, 115f")) {
            "4.1 zoom bar should be absent from the camera interface."
        }
        check(source.contains("state.fullscreenPreview")) { "Fullscreen preview state was not generated." }
        check(source.contains("onFullscreenPreview: () -> Unit")) { "Fullscreen action was not generated." }
        check(source.contains("r(18f, 172f, 52f, 52f)")) { "Fullscreen button is not below timer." }
        check(!source.contains("CPU: -- | GPU: --")) { "CPU/GPU demo placeholder was not removed." }

        // Ported from CameraUi (1).kt in BaoGiaHeo/CamUI-build:
        // deterministic, seamless 256px leather grain when no real Painter is supplied.
        check(source.contains("import androidx.compose.ui.graphics.painter.Painter")) { "Leather fallback import anchor missing." }
        if (!source.contains("import androidx.compose.ui.graphics.ImageBitmap")) {
            source = source.replace(
                "import androidx.compose.ui.graphics.painter.Painter",
                "import androidx.compose.ui.graphics.ImageBitmap\nimport androidx.compose.ui.graphics.painter.Painter"
            )
        }
        source = source.replace("import androidx.compose.ui.graphics.painter.Painter", """import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.runtime.produceState
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext""")
        val oldLeather = """@Composable
private fun BoxWithConstraintsScope.Leather(leather: Painter?, lightUi: Boolean) {
    val shape = RoundedCornerShape(d(60f))
    Box(r(1218f, 94f, 570f, 306f).clip(shape).border(1.dp, Color(0x33FFFFFF), shape)) {
        if (leather != null && !lightUi) {
            Image(leather, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Box(
                Modifier.fillMaxSize().background(
                    if (lightUi) Brush.verticalGradient(listOf(Color(0xFFE4E4E4), Color(0xFFB9B9B9)))
                    else Brush.verticalGradient(listOf(Color(0xFF1D1D1E), Color(0xFF0D0D0E)))
                )
            )
        }
        if (!lightUi) Box(Modifier.fillMaxSize().background(Color(0x59000000)))
    }
}"""
        check(source.contains(oldLeather)) { "Leather panel source anchor missing; procedural texture was not applied." }
        val proceduralLeather = """/**
 * Deterministic seamless fallback leather grain. Build once on Dispatchers.Default;
 * the UI only reuses the resulting tile, never regenerating pixels per frame.
 */
private fun buildLeatherTile(n: Int = 256): ImageBitmap {
    val cells = 14
    val cellSize = n.toFloat() / cells
    val random = java.util.Random(20261129L)
    val featureX = FloatArray(cells * cells) { random.nextFloat() }
    val featureY = FloatArray(cells * cells) { random.nextFloat() }
    val pixels = IntArray(n * n)
    for (y in 0 until n) {
        for (x in 0 until n) {
            val gridX = (x / cellSize).toInt()
            val gridY = (y / cellSize).toInt()
            var nearest = Float.MAX_VALUE
            var secondNearest = Float.MAX_VALUE
            for (offsetY in -1..1) {
                for (offsetX in -1..1) {
                    val wrappedX = ((gridX + offsetX) % cells + cells) % cells
                    val wrappedY = ((gridY + offsetY) % cells + cells) % cells
                    val index = wrappedY * cells + wrappedX
                    val dx = (gridX + offsetX + featureX[index]) * cellSize - x
                    val dy = (gridY + offsetY + featureY[index]) * cellSize - y
                    val distance = kotlin.math.sqrt(dx * dx + dy * dy)
                    if (distance < nearest) {
                        secondNearest = nearest
                        nearest = distance
                    } else if (distance < secondNearest) {
                        secondNearest = distance
                    }
                }
            }
            val edge = ((secondNearest - nearest) / cellSize).coerceIn(0f, 1f)
            val groove = 1f - kotlin.math.min(1f, edge / 0.22f)
            val dome = 1f - (nearest / (cellSize * 0.75f)).coerceIn(0f, 1f)
            val hash = (x * 73856093) xor (y * 19349663)
            val pore = if ((hash and 31) == 0) 9 else 0
            val gray = (0x25 + (dome * 15f).toInt() - (groove * 30f).toInt() - pore)
                .coerceIn(0, 255)
            pixels[y * n + x] =
                (0xFF shl 24) or (gray shl 16) or (gray shl 8) or (gray + 1).coerceAtMost(255)
        }
    }
    return android.graphics.Bitmap.createBitmap(
        pixels, n, n, android.graphics.Bitmap.Config.ARGB_8888
    ).asImageBitmap()
}

@Composable
private fun BoxWithConstraintsScope.Leather(leather: Painter?, lightUi: Boolean) {
    val shape = RoundedCornerShape(d(60f))
    val fallbackTile by produceState<ImageBitmap?>(null) {
        value = withContext(Dispatchers.Default) { buildLeatherTile() }
    }
    Box(
        r(1218f, 94f, 570f, 306f)
            .clip(shape)
            .drawWithCache {
                val vignette = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.Black.copy(alpha = if (lightUi) 0f else 0.14f)
                    ),
                    center = Offset(size.width * 0.50f, size.height * 0.46f),
                    radius = size.maxDimension * 0.78f
                )
                onDrawWithContent {
                    drawContent()
                    drawRect(vignette)
                    drawLine(
                        Color.White.copy(alpha = 0.11f),
                        Offset(18f, 1f),
                        Offset(size.width - 18f, 1f),
                        1.1f
                    )
                    drawLine(
                        Color.Black.copy(alpha = 0.22f),
                        Offset(18f, size.height - 1f),
                        Offset(size.width - 18f, size.height - 1f),
                        1.2f
                    )
                }
            }
            .border(1.dp, Color(0x33FFFFFF), shape)
    ) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(
                        if (lightUi) Color(0xFFE8EAEB) else Color(0xFF1D1D1E),
                        if (lightUi) Color(0xFFD1D5D7) else Color(0xFF151617),
                        if (lightUi) Color(0xFFB9BEC1) else Color(0xFF0D0D0E)
                    )
                )
            )
        )
        if (leather != null && !lightUi) {
            Image(leather, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        if (!lightUi) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.07f)))
        }
        // Real texture wins when supplied; otherwise use the generated grain above the dark layer.
        val tile = fallbackTile
        if (leather == null && tile != null && !lightUi) {
            Spacer(
                Modifier.fillMaxSize()
                    .drawWithCache {
                        val brush = ShaderBrush(
                            ImageShader(tile, TileMode.Repeated, TileMode.Repeated)
                        )
                        onDrawBehind { drawRect(brush) }
                    }
            )
        }
    }
}"""
        source = source.replace(oldLeather, proceduralLeather)
        check(source.contains("private fun buildLeatherTile(n: Int = 256)")) {
            "Procedural leather fallback helper was not generated."
        }
        check(source.contains("ImageShader(tile, TileMode.Repeated, TileMode.Repeated)")) {
            "Procedural leather fallback is not tiled seamlessly."
        }
        check(source.contains("produceState<ImageBitmap?>(null)")) {
            "Procedural leather tile must be created asynchronously and cached."
        }
        // 5.6.0 GÓI 1: one coordinate system for chassis, viewfinder, AF and right controls.
        val layoutCorrections = listOf(
            // Left body: 2576x1189 reference -> 1846x852 design canvas.
            "Offset(px(92f), py(24f)), Size(px(1072f), py(785f)), CornerRadius(px(72f))" to
                "Offset(px(102f), py(24f)), Size(px(1055f), py(789f)), CornerRadius(px(72f))",
            // Inner viewfinder bezel.
            "Offset(px(118f), py(49f)),\n    Size(px(922f), py(688f)),\n    CornerRadius(px(108f))" to
                "Offset(px(124f), py(56f)),\n    Size(px(918f), py(682f)),\n    CornerRadius(px(108f))",
            // Live image and its clipping now exactly follow the inner bezel. No arbitrary zoom.
            "r(129f, 60f, 900f, 680f).clip(RoundedCornerShape(d(97f))).graphicsLayer { scaleX = 1.04f; scaleY = 1.04f }" to
                "r(131f, 62f, 905f, 669f).clip(RoundedCornerShape(d(108f)))",
            "(129f + state.afX * 900f)" to "(131f + state.afX * 905f)",
            "(60f + state.afY * 680f)" to "(62f + state.afY * 669f)",
            "(129f + 900f * 0.5f)" to "(131f + 905f * 0.5f)",
            "(60f + 680f * 0.5f)" to "(62f + 669f * 0.5f)",
            // Right chassis frame and its edge highlights/shadows.
            "Offset(px(1199f), py(30f)),\n    Size(px(614f), py(785f))" to
                "Offset(px(1169f), py(30f)),\n    Size(px(665f), py(789f))",
            "Offset(px(1198f), py(28f)),\n    Size(px(614f), py(785f))" to
                "Offset(px(1168f), py(28f)),\n    Size(px(665f), py(789f))",
            "Offset(px(1197f), py(26f)),\n    Size(px(614f), py(785f))" to
                "Offset(px(1167f), py(26f)),\n    Size(px(665f), py(789f))",
            "Offset(px(1196f), py(24f)),\n    Size(px(614f), py(785f))" to
                "Offset(px(1166f), py(24f)),\n    Size(px(665f), py(789f))",
            "Offset(px(1200f), py(28f)),\n    Size(px(606f), py(777f))" to
                "Offset(px(1170f), py(28f)),\n    Size(px(657f), py(781f))",
            "Offset(px(1290f), py(26f)), Offset(px(1716f), py(26f))" to
                "Offset(px(1260f), py(26f)), Offset(px(1790f), py(26f))",
            "Offset(px(1198f), py(114f)), Offset(px(1198f), py(719f))" to
                "Offset(px(1168f), py(114f)), Offset(px(1168f), py(719f))",
            "Offset(px(1290f), py(807f)), Offset(px(1716f), py(807f))" to
                "Offset(px(1260f), py(811f)), Offset(px(1790f), py(811f))",
            "Offset(px(1808f), py(114f)), Offset(px(1808f), py(719f))" to
                "Offset(px(1829f), py(114f)), Offset(px(1829f), py(719f))",
            // Three side keys stay inside the left body and clear the bezel/frame.
            "r(1068f, 80f, 100f, 180f)" to "r(1056f, 113f, 78f, 83f)",
            "r(1068f, 274f, 100f, 180f)" to "r(1056f, 214f, 78f, 140f)",
            "r(1068f, 468f, 100f, 180f)" to "r(1056f, 386f, 78f, 169f)",
            // SS/ISO/K panel and its inner information window.
            "r(1218f, 94f, 570f, 306f)" to "r(1210f, 97f, 578f, 305f)",
            "r(1525f, 123f, 245f, 250f)" to "r(1535f, 132f, 214f, 241f)",
            // Model chip + Focus bar.
            "r(1218f, 405f, 150f, 42f)" to "r(1218f, 416f, 150f, 41f)",
            "r(1382f, 405f, 225f, 42f)" to "r(1382f, 416f, 225f, 41f)",
            "r(1390f, 405f, 210f, 20f)" to "r(1390f, 416f, 210f, 20f)",
            "r(1390f, 425f, 210f, 18f)" to "r(1390f, 437f, 210f, 18f)",
            // T/W and shutter: match the center, outer radius and vertical reference.
            "r(1630f, 417f, 150f, 155f)" to "r(1639f, 427f, 152f, 159f)",
            "r(1630f, 581f, 150f, 154f)" to "r(1639f, 594f, 152f, 159f)",
            "r(1290f, 502f, 244f, 244f)" to "r(1302f, 514f, 250f, 250f)"
        )
        for ((before, after) in layoutCorrections) {
            check(source.contains(before)) {
                "5.6.0 layout correction anchor is missing: ${before.take(120)}"
            }
            source = source.replace(before, after)
        }
        check(
            source.contains("r(131f, 62f, 905f, 669f)") &&
            source.contains("(131f + state.afX * 905f)") &&
            source.contains("(62f + state.afY * 669f)") &&
            source.contains("r(1056f, 113f, 78f, 83f)") &&
            source.contains("r(1056f, 214f, 78f, 140f)") &&
            source.contains("r(1056f, 386f, 78f, 169f)") &&
            source.contains("r(1302f, 514f, 250f, 250f)") &&
            !source.contains("scaleX = 1.04f; scaleY = 1.04f")
        ) {
            "5.6.0 GÓI 1 reference layout or AF geometry is incomplete."
        }


        check(
            source.contains("Offset(px(102f), py(24f))") &&
            source.contains("Size(px(1055f), py(789f))") &&
            source.contains("Offset(px(124f), py(56f))") &&
            source.contains("Size(px(918f), py(682f))") &&
            source.contains("Offset(px(1166f), py(24f))") &&
            source.contains("Size(px(665f), py(789f))")
        ) {
            "5.6.0 GÓI 1 frame/bezel bounds do not match the reference canvas."
        }
        val target = fuji320UiGeneratedSource.asFile
        target.parentFile.mkdirs()
        target.writeText(source, Charsets.UTF_8)
    }
}
// The generated CameraUi.kt is written into the regular main/java source tree before preBuild.

val shutterAudioBase64 = layout.projectDirectory.file("src/main/assets/fuji_mechanical_shutter_31.mp3.b64")
val shutterAudioResourceDirectory = layout.projectDirectory.dir("src/main/res/raw")
val shutterAudioResource = shutterAudioResourceDirectory.file("fuji_mechanical_shutter_31.mp3")

val generateFuji310ShutterAudio = tasks.register("generateFuji310ShutterAudio") {
    inputs.file(shutterAudioBase64)
    outputs.file(shutterAudioResource)
    doLast {
        val encoded = shutterAudioBase64.asFile.readText(Charsets.US_ASCII)
        val audioBytes = Base64.getMimeDecoder().decode(encoded)
        check(audioBytes.size > 2_000 && audioBytes.copyOfRange(0, 3).contentEquals("ID3".toByteArray())) {
            "Âm thanh màn trập 3.1.0 không phải MP3 hợp lệ."
        }
        shutterAudioResource.asFile.parentFile.mkdirs()
        shutterAudioResource.asFile.writeBytes(audioBytes)
    }
}

tasks.named("preBuild").configure {
    dependsOn(generateKk7FontResource, downloadSairaFontResources, generateFuji310ShutterAudio, generateFuji320ReferenceUi)
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
        optIn.add("androidx.camera.camera2.interop.ExperimentalCamera2Interop")
    }
}

dependencies {
    implementation("com.google.mlkit:face-detection:16.1.7")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:core:1.6.1")
    androidTestImplementation("androidx.test:rules:1.6.1")
    androidTestImplementation("androidx.test.uiautomator:uiautomator:2.3.0")
    val camerax = "1.6.2"
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.window:window:1.4.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("androidx.exifinterface:exifinterface:1.3.7")
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.camera:camera-core:$camerax")
    implementation("androidx.camera:camera-camera2:$camerax")
    implementation("androidx.camera:camera-lifecycle:$camerax")
    implementation("androidx.camera:camera-view:$camerax")
    implementation("androidx.camera:camera-video:$camerax")
    implementation("androidx.camera:camera-extensions:$camerax")
}
}{state.filterCount}", fs(16f), C.White)
                        }
                    }
                    item(key = "filter-original") {
                        CameraFilterRow("None", "Không (ảnh gốc)", state.activeFilterId == "None", state.lightUi) {
                            a.onFilterSelect("None")
                        }
                    }
                    items(state.filterRows, key = { row -> row.first }) { row ->
                        CameraFilterRow(row.first, row.second, state.activeFilterId == row.first, state.lightUi) {
                            a.onFilterSelect(row.first)
                        }
                    }
                }
            }"""
        check(source.contains(filterPanelOld)) { "Fuji 3.2 filter panel animation anchor not found." }
        val filterSwatchHelper = """@Composable
private fun FilterLookSwatch(id: String, selected: Boolean) {
    val key = id.lowercase()
    val colours = when {
        key.contains("acros") || key.contains("mono") || key.contains("tri_x") || key.contains("t_max") ->
            listOf(Color(0xFF17191B), Color(0xFF777B7E), Color(0xFFE7E7E4))
        key.contains("velvia") || key.contains("vivid") || key.contains("positive") || key.contains("ektar") ->
            listOf(Color(0xFFB82F4A), Color(0xFF238B76), Color(0xFFFFC34D))
        key.contains("eterna") || key.contains("s_log") || key.contains("soft_log") ->
            listOf(Color(0xFF172C42), Color(0xFF56757B), Color(0xFFB7AA91))
        key.contains("800t") || key.contains("cool") || key.contains("zeiss_cool") ->
            listOf(Color(0xFF164D78), Color(0xFF25A7B7), Color(0xFFB4A1C8))
        key.contains("gold") || key.contains("warm") || key.contains("nostalgic") ->
            listOf(Color(0xFF75432D), Color(0xFFD99A48), Color(0xFFF0D4A0))
        key.contains("portra") || key.contains("400h") || key.contains("astia") ->
            listOf(Color(0xFF805C62), Color(0xFFD29F86), Color(0xFFF0D6B4))
        key.contains("chrome") || key.contains("negative") ->
            listOf(Color(0xFF253F50), Color(0xFF68858A), Color(0xFFD2B28A))
        key.contains("bleach") || key.contains("street") || key.contains("leica") ->
            listOf(Color(0xFF202A32), Color(0xFF8A9291), Color(0xFFC5B69D))
        key.contains("agfa") ->
            listOf(Color(0xFF405D48), Color(0xFFB87956), Color(0xFFD9C4A2))
        else -> {
            val palettes = listOf(
                listOf(Color(0xFF5E778C), Color(0xFFD4AE82), Color(0xFF39454E)),
                listOf(Color(0xFFB55E4F), Color(0xFFE2B67A), Color(0xFF45343D)),
                listOf(Color(0xFF3E765F), Color(0xFFBACB92), Color(0xFF263F38)),
                listOf(Color(0xFF4E5E9B), Color(0xFFB7A0D2), Color(0xFF303A61)),
                listOf(Color(0xFF7A4B77), Color(0xFFDAA6BD), Color(0xFF452D4B)),
                listOf(Color(0xFF355F72), Color(0xFF8CC7CE), Color(0xFF243D50)),
                listOf(Color(0xFF8C7545), Color(0xFFD6CB9A), Color(0xFF4E4633)),
                listOf(Color(0xFF6E7480), Color(0xFFC0C8CD), Color(0xFF343B43))
            )
            palettes[(key.hashCode() and Int.MAX_VALUE) % palettes.size]
        }
    }
    Box(
        Modifier.size(d(54f), d(28f))
            .clip(RoundedCornerShape(d(7f)))
            .border(d(if (selected) 2f else 1f), if (selected) Color(0xFF70E5EE) else Color(0xFF8A9297), RoundedCornerShape(d(7f)))
    ) {
        Row(Modifier.fillMaxSize()) {
            colours.forEach { colour ->
                Box(Modifier.weight(1f).fillMaxHeight().background(colour))
            }
        }
        Box(Modifier.fillMaxWidth().height(d(4f)).align(Alignment.BottomCenter).background(Color(0x66808080)))
    }
}

"""
        source = source.replace("@Composable\nprivate fun CameraFilterRow(", filterSwatchHelper + "@Composable\nprivate fun CameraFilterRow(")
        source = source.replace(filterPanelOld, filterPanelNew)
        check(source.contains("private fun FilterLookSwatch(")) {
            "4.1 filter swatch helper was not generated."
        }
        check(source.contains("state.albumThumbnail")) {
            "4.1 recent-photo album slot was not generated."
        }
        source = source.replace(
            """                    state.filterRows.forEach { row ->
                        CameraFilterRow(row.first, row.second, state.activeFilterId == row.first, state.lightUi) { a.onFilterSelect(row.first) }
                    }""",
            """                    state.filterRows.forEach { row ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(9f))) {
                            FilterLookSwatch(row.first, state.activeFilterId == row.first)
                            Box(Modifier.weight(1f)) {
                                CameraFilterRow(row.first, row.second, state.activeFilterId == row.first, state.lightUi) { a.onFilterSelect(row.first) }
                            }
                        }
                    }"""
        )

        // The theme switch is in the narrow camera-body column, under Settings.
        val settingsButton = """        MetalButton(r(1028f, 377f, 84f, 164f), d(22f), onClick = actions.onSetting) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                IconMenu(Modifier.size(d(60f)), C.White)
            }
        }"""
        check(source.contains(settingsButton)) { "Fuji 3.2 Settings key anchor not found." }
        source = source.replace(settingsButton, settingsButton)
        // 3.5.0: restore the supplied leather body panel without changing camera geometry.
        source = source.replace(
            "Box(r(1180f, 95f, 565f, 297f).background(Color(0xFF87898B), RoundedCornerShape(d(42f))).border(d(2f), Color(0xFF55585A), RoundedCornerShape(d(42f))))",
            "Leather(leather, state.lightUi)"
        )
        source = source.replace(
            """                                a.onAfL()
                                a.onAeL()""",
            """                                a.onAfL()"""
        )
        source = source.replace(
            """            Tx("EV : " + String.format(Locale.US, "%.1f", s.ev), fs(21f), C.White, align = TextAlign.Start, family = FontFamily.SansSerif)""",
            """            Tx("EV : " + String.format(Locale.US, "%.1f", s.ev) + when {
                s.countdown > 0 -> "  ·  " + s.countdown + "s"
                s.timerSeconds > 0 -> "  ·  TMR " + s.timerSeconds + "s"
                else -> ""
            }, fs(21f), C.White, align = TextAlign.Start, family = FontFamily.SansSerif)"""
        )
        source = source.replace(
            """    Row(
        r(184f, 650f, 790f, 32f),""",
            """    if (s.batteryLow && s.batteryBlinkOn) {
        Box(r(184f, 580f, 155f, 23f), Alignment.CenterStart) {
            Tx("BATTERY LOW", fs(13f), C.Red, align = TextAlign.Start, family = FontFamily.SansSerif)
        }
    }
    Row(
        r(184f, 650f, 790f, 32f),"""
        )
        source = source.replace(
            """        // MÀN HÌNH PREVIEW""",
            """        MetalButton(r(18f, 110f, 52f, 52f), d(26f), if (state.timerSeconds > 0) C.Blue else null, onClick = actions.onTimerMenu) {
            Tx(if (state.timerSeconds > 0) state.timerSeconds.toString() + "s" else "TMR", fs(20f))
        }
        if (state.timerMenuVisible) {
            Row(
                Modifier.absoluteOffset(maxWidth * (78f / RW), maxHeight * (110f / RH))
                    .size(maxWidth * (300f / RW), maxHeight * (52f / RH))
                    .clip(RoundedCornerShape(d(12f)))
                    .background(Color(0xE91C252B))
                    .border(d(1.5f), Color(0xFF42D9EA), RoundedCornerShape(d(12f)))
                    .padding(d(4f)),
                horizontalArrangement = Arrangement.spacedBy(d(5f)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(3, 5, 10, 0).forEach { seconds ->
                    Box(
                        Modifier.weight(1f).fillMaxSize()
                            .clip(RoundedCornerShape(d(8f)))
                            .background(if (state.timerSeconds == seconds) Color(0xFF17616C) else Color(0xFF30383D))
                            .clickable { actions.onTimerSelect(seconds) },
                        contentAlignment = Alignment.Center
                    ) {
                        Tx(if (seconds == 0) "OFF" else seconds.toString() + "s", fs(18f), C.White)
                    }
                }
            }
        }
        // MÀN HÌNH PREVIEW"""
        )
        source = source.replace(
            """            if (!state.hideOsd) {
                val m = Color(0xCCFFFFFF); val w = 2f * u""",
            """            if (!state.hideOsd && state.levelVisible) {
                val centerX = (129f + 900f * 0.5f) * sx
                val centerY = (60f + 680f * 0.5f) * sy
                rotate(state.horizonRollDegrees, Offset(centerX, centerY)) {
                    val levelColor = if (kotlin.math.abs(state.horizonRollDegrees) <= 0.5f) C.Green else C.Yellow
                    drawLine(levelColor.copy(alpha = 0.85f), Offset(150f * sx, centerY), Offset(1008f * sx, centerY), 2.2f * u, StrokeCap.Round)
                    drawCircle(levelColor, 4f * u, Offset(centerX, centerY))
                }
            }
            if (!state.hideOsd) {
                val m = Color(0xCCFFFFFF); val w = 2f * u"""
        )
        source = source.replace(
            """        Tx("EV : " + String.format(Locale.US, "%.1f", s.ev), fs(21f), C.White, align = TextAlign.Start, family = FontFamily.SansSerif)""",
            """        Tx("EV : " + String.format(Locale.US, "%.1f", s.ev) + when {
                s.countdown > 0 -> "  ·  " + s.countdown + "s"
                s.timerSeconds > 0 -> "  ·  TMR " + s.timerSeconds + "s"
                else -> ""
            }, fs(21f), C.White, align = TextAlign.Start, family = FontFamily.SansSerif)"""
        )
        // Preserve the fully transformed source even when a generator invariant fails;
        // this is uploaded by the debug workflow so exact string anchors can be repaired.
        val diagnosticGeneratedUi = fuji320UiGeneratedSource.asFile
        diagnosticGeneratedUi.parentFile.mkdirs()
        diagnosticGeneratedUi.writeText(source, Charsets.UTF_8)

        check(source.startsWith("package com.example.camui")) {
            "Fuji 4.0 generated source lost its Kotlin package declaration."
        }
        val fuji410UiImports = listOf(
            "import androidx.compose.foundation.Image",
            "import androidx.compose.foundation.border",
            "import androidx.compose.foundation.layout.fillMaxHeight",
            "import androidx.compose.ui.draw.clip",
            "import androidx.compose.ui.layout.ContentScale",
            "import androidx.compose.ui.graphics.ImageBitmap"
        )
        fuji410UiImports.forEach { importLine ->
            if (!source.contains(importLine)) {
                source = source.replace(
                    "package com.example.camui",
                    "package com.example.camui\n" + importLine
                )
            }
        }
        check(source.contains("Leather(leather, state.lightUi)")) {
            "Fuji 4.0 right control panel did not receive its Leather background."
        }
        check(source.contains("state.timerMenuVisible")) {
            "Fuji 4.0 timer menu was not inserted into CameraUi."
        }
        check(source.contains("BATTERY LOW")) {
            "Fuji 4.0 battery warning HUD was not inserted into CameraUi."
        }
        source = source.replace(
            """    val batteryBlinkOn: Boolean = true,
)""",
            """    val batteryBlinkOn: Boolean = true,
    val albumThumbnail: ImageBitmap? = null,
    val isProcessing: Boolean = false,
)"""
        )
        check(source.contains("state.horizonRollDegrees")) {
            "Fuji 4.0 horizon level overlay was not inserted into CameraUi."
        }
        check(!source.contains("a.onAeL()")) {
            "Fuji 4.0 preview long-press still invokes the old AE lock callback."
        }
        source = source.replace(
            """    val afState: AfState = AfState.IDLE,
)""",
            """    val afState: AfState = AfState.IDLE,
    val timerSeconds: Int = 0,
    val timerMenuVisible: Boolean = false,
    val countdown: Int = 0,
    val levelVisible: Boolean = false,
    val horizonRollDegrees: Float = 0f,
    val batteryLow: Boolean = false,
    val batteryBlinkOn: Boolean = true,
    val albumThumbnail: ImageBitmap? = null,
    val isProcessing: Boolean = false,
    val zoomBarVisible: Boolean = false,
    val fullscreenPreview: Boolean = false,
    val nightShotEnabled: Boolean = false,
    val nightShotDurationSeconds: Int = 5,
)"""
        )
        check(source.contains("val albumThumbnail: ImageBitmap? = null")) {
            "4.1 recent-photo thumbnail state was not added to camera UI state."
        }
        check(source.contains("val isProcessing: Boolean = false")) {
            "4.1 processing status was not added to camera UI state."
        }
        check(source.contains("val zoomBarVisible: Boolean = false")) {
            "4.0 zoomBarVisible state field was not generated."
        }
        check(source.windowed("val zoomBarVisible: Boolean = false".length)
            .count { it == "val zoomBarVisible: Boolean = false" } == 1) {
            "CameraUi must contain exactly one zoomBarVisible state field."
        }
        check(source.contains("val fullscreenPreview: Boolean = false")) {
            "4.0 fullscreen preview state field was not generated."
        }
        check(source.contains("val nightShotEnabled: Boolean = false")) {
            "4.0 Night Shot enabled state field was not generated."
        }
        check(source.contains("val nightShotDurationSeconds: Int = 5")) {
            "4.0 Night Shot duration state field was not generated."
        }
        source = source.replace(
            """    val onKelvinFraction: (Float) -> Unit = {},
    val onZoomFinished: () -> Unit = {},""",
            """    val onKelvinFraction: (Float) -> Unit = {},
    val onShutterAuto: () -> Unit = {},
    val onIsoAuto: () -> Unit = {},
    val onKelvinAuto: () -> Unit = {},
    val onTimerMenu: () -> Unit = {},
    val onTimerSelect: (Int) -> Unit = {},
    val onZoomFinished: () -> Unit = {},"""
        )
        source = source.replace(
            """    onChange: (Float) -> Unit,
    onFinished: () -> Unit = {},
) {
    val current by rememberUpdatedState(onChange)
    var trackWidth by remember { mutableStateOf(1f) }""",
            """    onChange: (Float) -> Unit,
    onFinished: () -> Unit = {},
    onAuto: () -> Unit = {},
) {
    val current by rememberUpdatedState(onChange)
    var trackWidth by remember { mutableStateOf(1f) }
    var dragFraction by remember { mutableStateOf(fraction.coerceIn(0f, 1f)) }
    var isDragging by remember { mutableStateOf(false) }"""
        )
        source = source.replace(
            """                .pointerInput(Unit) {
                    detectHorizontalDragGestures(onDragEnd = onFinished, onDragCancel = onFinished) { change, _ ->
                        change.consume()
                        current((change.position.x / trackWidth).coerceIn(0f, 1f))
                    }
                }
                .pointerInput(Unit) { detectTapGestures { current((it.x / trackWidth).coerceIn(0f, 1f)); onFinished() } },""",
            """                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { start ->
                            isDragging = true
                            dragFraction = (start.x / trackWidth).coerceIn(0f, 1f)
                            current(dragFraction)
                        },
                        onDragEnd = { isDragging = false; onFinished() },
                        onDragCancel = { isDragging = false; onFinished() }
                    ) { change, _ ->
                        change.consume()
                        dragFraction = (change.position.x / trackWidth).coerceIn(0f, 1f)
                        current(dragFraction)
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures {
                        val selected = (it.x / trackWidth).coerceIn(0f, 1f)
                        dragFraction = selected
                        current(selected)
                        onFinished()
                    }
                },"""
        )
        source = source.replace(
            """drawCircle(Color.White, size.height * 0.43f, Offset(size.width * fraction.coerceIn(0f, 1f), cy))""",
            """drawCircle(Color.White, size.height * 0.43f, Offset(size.width * (if (isDragging) dragFraction else fraction).coerceIn(0f, 1f), cy))"""
        )
        source = source.replace(
            """        Box(Modifier.width(d(72f)), Alignment.CenterStart) { Tx(rightText, fs(18f), Color.White, align = TextAlign.Start) }""",
            """        Box(Modifier.width(d(66f)), Alignment.CenterEnd) {
            Tx(if (valueText == "AUTO" || valueText == "ISO AUTO") "--" else valueText, fs(14f), Color.White, align = TextAlign.End)
        }
        Box(
            Modifier.width(d(57f)).height(d(30f))
                .clip(RoundedCornerShape(d(9f)))
                .background(Color(0xFF26343A))
                .border(d(1f), Color(0xFF55DCE8), RoundedCornerShape(d(9f)))
                .clickable(onClick = onAuto),
            Alignment.Center
        ) { Tx(rightText, fs(14f), Color(0xFF7CF4F4)) }"""
        )
        source = source.replace(
            """            r(1188f, 151f, 300f, 54f), "SS", state.ss, state.shutter01, "AUTO", actions.onShutterFraction, actions.onSensorFinished
        )""",
            """            r(1188f, 151f, 300f, 54f), "SS", state.ss, state.shutter01, "AUTO", actions.onShutterFraction, actions.onSensorFinished,
            onAuto = actions.onShutterAuto
        )"""
        )
        source = source.replace(
            """            r(1188f, 211f, 300f, 54f), "ISO", state.iso, state.iso01, "AUTO", actions.onIsoFraction, actions.onSensorFinished
        )""",
            """            r(1188f, 211f, 300f, 54f), "ISO", state.iso, state.iso01, "AUTO", actions.onIsoFraction, actions.onSensorFinished,
            onAuto = actions.onIsoAuto
        )"""
        )
        source = source.replace(
            """            r(1188f, 271f, 300f, 54f), "K", state.kelvin, state.kelvin01, "AUTO", actions.onKelvinFraction, actions.onSensorFinished
        )""",
            """            r(1188f, 271f, 300f, 54f), "K", state.kelvin, state.kelvin01, "AUTO", actions.onKelvinFraction, actions.onSensorFinished,
            onAuto = actions.onKelvinAuto
        )"""
        )
        check(source.contains("val timerSeconds: Int = 0")) { "Camera timer state generation failed." }
        check(source.contains("onKelvinAuto")) { "Auto WB action generation failed." }
        check(source.contains("onAuto = actions.onShutterAuto")) { "SS Auto control not wired." }
        check(source.contains("isDragging) dragFraction")) { "Slider thumb tracking missing." }
        source = source.replace(
            """    val onAfL: () -> Unit = {},""",
            """    val onAfL: (Float, Float) -> Unit = { _, _ -> },"""
        )
        source = source.replace(
            """                            onLongPress = {
                                a.onAfL()
                            }""",
            """                            onLongPress = { point ->
                                a.onAfL(
                                    (point.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                                    (point.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                )
                            }"""
        )
        source = source.replace(
            """onClick = a.onAfL""",
            """onClick = { a.onAfL(0.5f, 0.5f) }"""
        )
        source = source.replace(
            """            onAfL = { s = s.copy(afLocked = !s.afLocked) },""",
            """            onAfL = { _, _ -> s = s.copy(afLocked = !s.afLocked) },"""
        )
        check(source.contains("val onAfL: (Float, Float) -> Unit")) { "AF-L touch coordinate callback not generated." }
        check(source.contains("point.x / size.width")) { "AF-L long press point not forwarded." }
        check(source.startsWith("package com.example.camui")) {
            "Fuji 3.2 reference UI archive has an invalid Kotlin package."
        }

        // 3.5.0 follow-up: add clean preview fullscreen and remove demo telemetry placeholders.
        source = source.replace(
            """    val batteryBlinkOn: Boolean = true,
)""",
            """    val batteryBlinkOn: Boolean = true,
    val fullscreenPreview: Boolean = false,
    val nightShotEnabled: Boolean = false,
    val nightShotDurationSeconds: Int = 5,
)"""
        )
        source = source.replace(
            """    val onTimerSelect: (Int) -> Unit = {},
    val onZoomFinished: () -> Unit = {},""",
            """    val onTimerSelect: (Int) -> Unit = {},
    val onFullscreenPreview: () -> Unit = {},
    val onCycleNightShot: () -> Unit = {},
    val onZoomFinished: () -> Unit = {},"""
        )
        source = source.replace(
            """val cameraSummary: List<String> = listOf("Template: 29°C", "CPU: -- | GPU: --", "1080P", "30FPS"),""",
            """val cameraSummary: List<String> = listOf("1080P", "30FPS"),"""
        )

        source = source.replace(
            """val lunaSummary: String = "LunaDream 3.0 · 180 MP",""",
            """val lunaSummary: String = "Original","""
        )
        source = source.replace(
            """Tx("LUNADREAM ${'$'}{state.lunaLabel ?: "3.0"}", fs(20f))""",
            """Tx(if (state.lunaLabel == null) "ORIGINAL" else "LUNADREAM ${'$'}{state.lunaLabel}", fs(20f))"""
        )
        check(source.contains("""if (state.lunaLabel == null) "ORIGINAL" """.trimEnd())) {
            "3.5.0 Original camera mode label missing."
        }

        source = source.replace(
            """    val torchEnabled: Boolean = false,""",
            """    val torchEnabled: Boolean = false,
    val flashPulseEnabled: Boolean = false,"""
        )
        val flashButtonOld = """        MetalButton(r(18f, 48f, 52f, 52f), d(26f), if (state.torchEnabled) C.Yellow else null, onClick = actions.onFlash) {
            IconFlash(Modifier.size(d(30f)), if (state.torchEnabled) C.Yellow else if (state.lightUi) Color.Black else Color.White)
        }"""
        val flashButtonNew = """        MetalButton(
            r(18f, 48f, 52f, 52f),
            d(26f),
            when {
                state.torchEnabled -> C.Yellow
                state.flashPulseEnabled -> Color(0xFF48C7F0)
                else -> null
            },
            onClick = actions.onFlash
        ) {
            if (state.torchEnabled) {
                IconTorch(Modifier.size(d(30f)), C.Yellow)
            } else {
                IconFlash(
                    Modifier.size(d(30f)),
                    if (state.flashPulseEnabled) Color(0xFF48C7F0)
                    else if (state.lightUi) Color.Black else Color.White
                )
            }
        }"""
        check(source.contains(flashButtonOld)) { "3.5.0 flash button template missing." }
        source = source.replace(flashButtonOld, flashButtonNew)
        source = source.replace(
            """@Composable
private fun IconLeaf(m: Modifier, c: Color) = Canvas(m) {""",
            """@Composable
private fun IconTorch(m: Modifier, c: Color) = Canvas(m) {
    val center = Offset(size.width * 0.5f, size.height * 0.5f)
    val inner = size.minDimension * 0.16f
    val outerStart = size.minDimension * 0.29f
    val outerEnd = size.minDimension * 0.43f
    drawCircle(c, inner, center)
    for (i in 0..7) {
        val angle = i * Math.PI / 4.0
        val dx = kotlin.math.cos(angle).toFloat()
        val dy = kotlin.math.sin(angle).toFloat()
        drawLine(
            c,
            Offset(center.x + dx * outerStart, center.y + dy * outerStart),
            Offset(center.x + dx * outerEnd, center.y + dy * outerEnd),
            size.minDimension * 0.075f,
            StrokeCap.Round
        )
    }
}

@Composable
private fun IconLeaf(m: Modifier, c: Color) = Canvas(m) {"""
        )
        check(source.contains("state.flashPulseEnabled") && source.contains("IconTorch(")) {
            "3.5.0 flash mode icon states were not generated."
        }

        source = source.replace(
            """    val fullscreenPreview: Boolean = false,\n)""",
            """    val fullscreenPreview: Boolean = false,\n    val nightShotEnabled: Boolean = false,\n    val nightShotDurationSeconds: Int = 5,\n    val zoomBarVisible: Boolean = false,\n)"""
        )
        source = source.replace(
            """    val onFullscreenPreview: () -> Unit = {},\n    val onZoomFinished: () -> Unit = {},""",
            """    val onFullscreenPreview: () -> Unit = {},\n    val onCycleNightShot: () -> Unit = {},\n    val onZoomFinished: () -> Unit = {},"""
        )
        source = source.replace("Offset(px(98f), py(24f)), Size(px(1030f), py(768f)), CornerRadius(px(76f))", "Offset(px(92f), py(24f)), Size(px(1072f), py(785f)), CornerRadius(px(72f))")
        source = source.replace("Color(0x55FFFFFF), Offset(px(10f), py(75f)), Size(px(1275f), py(715f)),\n            CornerRadius(px(60f)), style = Stroke(px(2f))", "Color(0x99C1C7CA), Offset(px(92f), py(24f)), Size(px(1072f), py(785f)),\n            CornerRadius(px(72f)), style = Stroke(px(3.5f))")
        source = source.replace("r(112f, 48f, 913f, 682f).clip(RoundedCornerShape(d(40f)))", "r(129f, 60f, 900f, 680f).clip(RoundedCornerShape(d(97f))).graphicsLayer { scaleX = 1.04f; scaleY = 1.04f }")

        // 5.3.0 draws the right chassis in the same cached Chrome background Canvas
        // as the left body, at the "đường kẻ + chân trang" anchor below. Do not
        // require a separate body(bodyRect...) composable call in this generated UI.
        check(source.contains("        // đường kẻ + chân trang")) {
            "Chrome() background Canvas anchor missing; cannot add the right control frame safely."
        }
        source = source.replace("(112f + state.afX * 913f)", "(129f + state.afX * 900f)")
        source = source.replace("(48f + state.afY * 682f)", "(60f + state.afY * 680f)")
        source = source.replace("(112f + 913f * 0.5f)", "(129f + 900f * 0.5f)")
        source = source.replace("(48f + 682f * 0.5f)", "(60f + 680f * 0.5f)")
        source = source.replace("Offset(190f * sx, centerY), Offset(947f * sx, centerY)", "Offset(150f * sx, centerY), Offset(1008f * sx, centerY)")
        source = source.replace("Offset(82f * sx, 143f * sy), Offset(104f * sx, 143f * sy)", "Offset(119f * sx, 155f * sy), Offset(145f * sx, 155f * sy)")
        source = source.replace("Offset(82f * sx, 143f * sy), Offset(82f * sx, 165f * sy)", "Offset(119f * sx, 155f * sy), Offset(119f * sx, 181f * sy)")
        source = source.replace("Offset(1085f * sx, 143f * sy), Offset(1063f * sx, 143f * sy)", "Offset(1040f * sx, 155f * sy), Offset(1014f * sx, 155f * sy)")
        source = source.replace("Offset(1085f * sx, 143f * sy), Offset(1085f * sx, 165f * sy)", "Offset(1040f * sx, 155f * sy), Offset(1040f * sx, 181f * sy)")
        source = source.replace("Offset(1085f * sx, 662f * sy), Offset(1063f * sx, 662f * sy)", "Offset(1040f * sx, 660f * sy), Offset(1014f * sx, 660f * sy)")
        source = source.replace("Offset(1085f * sx, 662f * sy), Offset(1085f * sx, 640f * sy)", "Offset(1040f * sx, 660f * sy), Offset(1040f * sx, 634f * sy)")
        // The side-key column contains exactly three tall, evenly spaced keys.
        source = source.replace("r(1028f, 110f, 84f, 80f)", "r(1068f, 80f, 100f, 180f)")
        source = source.replace("r(1028f, 210f, 84f, 133f)", "r(1068f, 274f, 100f, 180f)")
        source = source.replace("r(1028f, 377f, 84f, 164f)", "r(1068f, 468f, 100f, 180f)")
        check(
            source.contains("r(1068f, 80f, 100f, 180f)") &&
            source.contains("r(1068f, 274f, 100f, 180f)") &&
            source.contains("r(1068f, 468f, 100f, 180f)")
        ) { "5.4.0 side-key column bounds were not generated." }
        source = source.replace("drawReticle(Offset(cx, cy), u, col)", "")
        check(!hudReplacement.contains("HudText(\"AF-L\"")) {
            "AF-L badge must not be present in the 5.6.0 HUD."
        }
        check(!hudReplacement.contains("1080P/30FPS")) {
            "1080P/30FPS badge must not be present in the 5.6.0 HUD."
        }
        check(hudReplacement.contains("BatteryIcon(") && hudReplacement.contains("HudText(s.ss")) {
            "5.6.0 HUD must retain battery and per-character numeric readouts."
        }

        // Remove the three obsolete white L-shaped preview corner guides.
        source = source.replace("""            if (!state.hideOsd) {
                val m = Color(0xCCFFFFFF); val w = 2f * u
                drawLine(m, Offset(119f * sx, 155f * sy), Offset(145f * sx, 155f * sy), w)
                drawLine(m, Offset(119f * sx, 155f * sy), Offset(119f * sx, 181f * sy), w)
                drawLine(m, Offset(1040f * sx, 155f * sy), Offset(1014f * sx, 155f * sy), w)
                drawLine(m, Offset(1040f * sx, 155f * sy), Offset(1040f * sx, 181f * sy), w)
                drawLine(m, Offset(1040f * sx, 660f * sy), Offset(1014f * sx, 660f * sy), w)
                drawLine(m, Offset(1040f * sx, 660f * sy), Offset(1040f * sx, 634f * sy), w)
            }""", "")
        check(
            !source.contains("Offset(119f * sx, 155f * sy)") &&
            !source.contains("Offset(1040f * sx, 660f * sy)")
        ) { "Legacy three white preview corner guides remain in generated CameraUi." }

        source = source.replace("r(1180f, 95f, 565f, 297f)", "r(1218f, 94f, 570f, 306f)")
        source = source.replace("r(1188f, 151f, 300f, 54f)", "r(1230f, 145f, 276f, 52f)")
        source = source.replace("r(1188f, 211f, 300f, 54f)", "r(1230f, 205f, 276f, 52f)")
        source = source.replace("r(1188f, 271f, 300f, 54f)", "r(1230f, 265f, 276f, 52f)")
        source = source.replace("r(1488f, 130f, 230f, 234f)", "r(1525f, 123f, 245f, 250f)")
        source = source.replace("r(1214f, 337f, 45f, 38f)", "r(1230f, 326f, 45f, 38f)")
        source = source.replace("r(1260f, 338f, 180f, 36f)", "r(1277f, 327f, 200f, 36f)")
        source = source.replace("r(1448f, 337f, 62f, 38f)", "r(1485f, 326f, 62f, 38f)")
        source = source.replace("r(1182f, 405f, 150f, 42f)", "r(1218f, 405f, 150f, 42f)")
        source = source.replace("r(1344f, 405f, 222f, 42f)", "r(1382f, 405f, 225f, 42f)")
        source = source.replace("r(1352f, 405f, 205f, 20f)", "r(1390f, 405f, 210f, 20f)")
        source = source.replace("r(1350f, 425f, 205f, 18f)", "r(1390f, 425f, 210f, 18f)")
        source = source.replace("r(1598f, 417f, 150f, 155f)", "r(1630f, 417f, 150f, 155f)")
        source = source.replace("r(1598f, 581f, 150f, 154f)", "r(1630f, 581f, 150f, 154f)")
        source = source.replace("r(1268f, 502f, 244f, 244f)", "r(1290f, 502f, 244f, 244f)")
        source = source.replace("r(438f, 734f, 235f, 43f)", "r(508f, 748f, 235f, 43f)")
        source = source.replace("val ly = py(752f)", "val ly = py(770f)")
        source = source.replace("Offset(px(150f), ly), Offset(px(436f), ly)", "Offset(px(130f), ly), Offset(px(490f), ly)")
        source = source.replace("Offset(px(672f), ly), Offset(px(1074f), ly)", "Offset(px(760f), ly), Offset(px(1138f), ly)")
        source = source.replace("        // cột giữa\n        drawRoundRect(\n            Color(0xFF161719), Offset(px(1018f), py(96f)), Size(px(110f), py(580f)), CornerRadius(px(22f)),\n        )\n        drawRoundRect(\n            Color(0xFF2C2D30), Offset(px(1018f), py(96f)), Size(px(110f), py(580f)),\n            CornerRadius(px(22f)), style = Stroke(px(1.5f)),\n        )\n", "")
        source = source.replace(
            "        // đường kẻ + chân trang",
            """
        drawRoundRect(
            Color(0x88C3C8CA),
            Offset(px(118f), py(49f)),
            Size(px(922f), py(688f)),
            CornerRadius(px(108f)),
            style = Stroke(px(1.6f))
        )
        listOf(126f to 57f, 1032f to 57f, 126f to 744f, 1032f to 744f).forEach { (x, y) ->
            drawCircle(Color(0xFF303437), px(5.5f), Offset(px(x), py(y)))
            drawCircle(Color(0xFFB7BDC0), px(3.2f), Offset(px(x), py(y)))
            drawLine(Color(0xFF50575A), Offset(px(x - 1.8f), py(y)), Offset(px(x + 1.8f), py(y)), px(0.8f))
        }
        drawLine(Color(0x556F7C80), Offset(px(156f), py(74f)), Offset(px(1005f), py(74f)), px(1f))
        drawLine(Color(0x556F7C80), Offset(px(156f), py(726f)), Offset(px(1005f), py(726f)), px(1f))
        // 5.3.0 RIGHT CONTROL FRAME: same background Canvas as the left camera body.
        // px/py keep the frame aligned in normal and reverse landscape, independent of DPI.
        drawRoundRect(
            Color(0x12000000),
            Offset(px(1199f), py(30f)),
            Size(px(614f), py(785f)),
            CornerRadius(px(94f))
        )
        drawRoundRect(
            Color(0x1A000000),
            Offset(px(1198f), py(28f)),
            Size(px(614f), py(785f)),
            CornerRadius(px(93f))
        )
        drawRoundRect(
            Color(0x22000000),
            Offset(px(1197f), py(26f)),
            Size(px(614f), py(785f)),
            CornerRadius(px(92f))
        )
        drawRoundRect(
            Brush.verticalGradient(
                colors = listOf(Color(0xFF303133), Color(0xFF2A2A2A), Color(0xFF202123)),
                startY = py(24f),
                endY = py(809f)
            ),
            Offset(px(1196f), py(24f)),
            Size(px(614f), py(785f)),
            CornerRadius(px(90f))
        )
        drawRoundRect(
            Color(0xFF4A4A4A),
            Offset(px(1196f), py(24f)),
            Size(px(614f), py(785f)),
            CornerRadius(px(90f)),
            style = Stroke(px(5f))
        )
        drawRoundRect(
            Color(0x44FFFFFF),
            Offset(px(1200f), py(28f)),
            Size(px(606f), py(777f)),
            CornerRadius(px(86f)),
            style = Stroke(px(1.1f))
        )
        drawLine(Color(0x66FFFFFF), Offset(px(1290f), py(26f)), Offset(px(1716f), py(26f)), px(1.4f))
        drawLine(Color(0x44FFFFFF), Offset(px(1198f), py(114f)), Offset(px(1198f), py(719f)), px(1.4f))
        drawLine(Color(0x66000000), Offset(px(1290f), py(807f)), Offset(px(1716f), py(807f)), px(1.6f))
        drawLine(Color(0x77000000), Offset(px(1808f), py(114f)), Offset(px(1808f), py(719f)), px(1.6f))
        // đường kẻ + chân trang
            """.trimIndent()
        )
        check(source.contains("5.3.0 RIGHT CONTROL FRAME")) {
            "5.3.0 right control frame was not generated."
        }
        check(source.contains("Offset(px(1196f), py(24f))") &&
            source.contains("Size(px(614f), py(785f))") &&
            source.contains("CornerRadius(px(90f))")) {
            "Base right control frame geometry is incomplete before the 5.6.0 final layout pass."
        }
        source = source.replace("        // MÀN HÌNH PREVIEW", "        MetalButton(\n            r(18f, 234f, 52f, 52f),\n            d(26f),\n            if (state.nightShotEnabled) Color(0xFF315D72) else null,\n            onClick = actions.onCycleNightShot\n        ) {\n            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {\n                FujiIconGlyph(\"moon\", Modifier.size(d(22f)), if (state.nightShotEnabled) Color(0xFF9DECF4) else C.White)\n                Tx(if (state.nightShotEnabled) state.nightShotDurationSeconds.toString() + \"s\" else \"NIGHT\", fs(10f), C.White)\n            }\n        }\n        // MÀN HÌNH PREVIEW")
        source = source.replace("        BatteryIcon(Modifier.width(d(56f)).height(d(25f)), s.batteryPct, s.batteryLook)\n        Box(Modifier.width(d(30f)).height(d(27f)).border(d(1f), C.White, RoundedCornerShape(d(4f))), Alignment.Center) {", "        BatteryIcon(Modifier.width(d(56f)).height(d(25f)), s.batteryPct, s.batteryLook)\n        if (s.nightShotEnabled) {\n            FujiIconGlyph(\"moon\", Modifier.size(d(19f)), Color(0xFF9DECF4))\n            Tx(s.nightShotDurationSeconds.toString() + \"s\", fs(14f), Color(0xFF9DECF4), family = FontFamily.SansSerif)\n        }\n        Box(Modifier.width(d(30f)).height(d(27f)).border(d(1f), C.White, RoundedCornerShape(d(4f))), Alignment.Center) {")
        source = source.replace("r(184f, 608f, 330f, 32f)", "r(184f, 608f, 500f, 32f)")
        source = source.replace(
            "Box(Modifier.width(d(125f)).height(d(27f)), Alignment.CenterStart)",
            "Box(Modifier.width(d(210f)).height(d(27f)), Alignment.CenterStart)"
        )
        source = source.replace("CameraFilterRow(row.first, \"FUJIFILM: \" + row.second, state.activeFilterId == row.first, state.lightUi)", "CameraFilterRow(row.first, row.second, state.activeFilterId == row.first, state.lightUi)")
        check(source.contains("nightShotEnabled") && source.contains("onCycleNightShot") && source.contains("r(18f, 234f, 52f, 52f)")) { "4.0 Night Shot HUD key was not generated." }
        val fullscreenButton = """        MetalButton(r(18f, 172f, 52f, 52f), d(26f), onClick = actions.onFullscreenPreview) {
            Canvas(Modifier.size(d(30f))) {
                val w = size.width
                val a = w * 0.16f
                val b = w * 0.42f
                val c = w * 0.58f
                val far = w * 0.84f
                val stroke = w * 0.075f
                drawLine(C.White, Offset(a, b), Offset(a, a), stroke, StrokeCap.Round)
                drawLine(C.White, Offset(a, a), Offset(b, a), stroke, StrokeCap.Round)
                drawLine(C.White, Offset(c, a), Offset(far, a), stroke, StrokeCap.Round)
                drawLine(C.White, Offset(far, a), Offset(far, b), stroke, StrokeCap.Round)
                drawLine(C.White, Offset(a, c), Offset(a, far), stroke, StrokeCap.Round)
                drawLine(C.White, Offset(a, far), Offset(b, far), stroke, StrokeCap.Round)
                drawLine(C.White, Offset(c, far), Offset(far, far), stroke, StrokeCap.Round)
                drawLine(C.White, Offset(far, c), Offset(far, far), stroke, StrokeCap.Round)
            }
        }
"""
        check(source.contains("        // MÀN HÌNH PREVIEW")) { "Preview insertion point missing." }
        source = source.replace(
            """        // MÀN HÌNH PREVIEW""",
            fullscreenButton + """        // MÀN HÌNH PREVIEW"""
        )
        val rootOpen = """BoxWithConstraints(modifier.fillMaxSize().background(if (state.lightUi) Color(0xFFE6E6E6) else Color(0xFF080809))) {
        Chrome()"""
        check(source.contains(rootOpen)) { "Fullscreen root insertion point missing." }
        source = source.replace(
            rootOpen,
            """BoxWithConstraints(modifier.fillMaxSize().background(if (state.lightUi) Color(0xFFE6E6E6) else Color(0xFF080809))) {
        if (state.fullscreenPreview) {
            Box(Modifier.fillMaxSize().background(Color.Black)) { preview() }
            MetalButton(r(18f, 18f, 52f, 52f), d(26f), onClick = actions.onFullscreenPreview) {
                Tx("×", fs(30f), C.White)
            }
        } else {
        Chrome()"""
        )
        val uiEnd = """    }
}

// ---------------------------------------------------------------------
// 11. BẢN THỬ: gọi CameraUiDemo() để xem giao diện chạy được chưa"""
        check(source.contains(uiEnd)) { "Fullscreen branch closing point missing." }
        source = source.replace(
            uiEnd,
            """        }
    }
}

// ---------------------------------------------------------------------
// 11. BẢN THỬ: gọi CameraUiDemo() để xem giao diện chạy được chưa"""
        )
        source = source.replace(
            """        if (state.zoomBarVisible) {
            ZoomBar(
                r(402f, 115f, 385f, 25f),
                state.zoom01,
                state.zoomText,
                fs(24f),
                actions.onZoomFraction,
                actions.onZoomFinished
            )
        }
        // ô AF + 3 góc khung""",
            """        // ô AF + 3 góc khung"""
        )
        check(!source.contains("ZoomBar(\n                r(402f, 115f")) {
            "4.1 zoom bar should be absent from the camera interface."
        }
        check(source.contains("state.fullscreenPreview")) { "Fullscreen preview state was not generated." }
        check(source.contains("onFullscreenPreview: () -> Unit")) { "Fullscreen action was not generated." }
        check(source.contains("r(18f, 172f, 52f, 52f)")) { "Fullscreen button is not below timer." }
        check(!source.contains("CPU: -- | GPU: --")) { "CPU/GPU demo placeholder was not removed." }

        // Ported from CameraUi (1).kt in BaoGiaHeo/CamUI-build:
        // deterministic, seamless 256px leather grain when no real Painter is supplied.
        check(source.contains("import androidx.compose.ui.graphics.painter.Painter")) { "Leather fallback import anchor missing." }
        if (!source.contains("import androidx.compose.ui.graphics.ImageBitmap")) {
            source = source.replace(
                "import androidx.compose.ui.graphics.painter.Painter",
                "import androidx.compose.ui.graphics.ImageBitmap\nimport androidx.compose.ui.graphics.painter.Painter"
            )
        }
        source = source.replace("import androidx.compose.ui.graphics.painter.Painter", """import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.runtime.produceState
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext""")
        val oldLeather = """@Composable
private fun BoxWithConstraintsScope.Leather(leather: Painter?, lightUi: Boolean) {
    val shape = RoundedCornerShape(d(60f))
    Box(r(1218f, 94f, 570f, 306f).clip(shape).border(1.dp, Color(0x33FFFFFF), shape)) {
        if (leather != null && !lightUi) {
            Image(leather, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Box(
                Modifier.fillMaxSize().background(
                    if (lightUi) Brush.verticalGradient(listOf(Color(0xFFE4E4E4), Color(0xFFB9B9B9)))
                    else Brush.verticalGradient(listOf(Color(0xFF1D1D1E), Color(0xFF0D0D0E)))
                )
            )
        }
        if (!lightUi) Box(Modifier.fillMaxSize().background(Color(0x59000000)))
    }
}"""
        check(source.contains(oldLeather)) { "Leather panel source anchor missing; procedural texture was not applied." }
        val proceduralLeather = """/**
 * Deterministic seamless fallback leather grain. Build once on Dispatchers.Default;
 * the UI only reuses the resulting tile, never regenerating pixels per frame.
 */
private fun buildLeatherTile(n: Int = 256): ImageBitmap {
    val cells = 14
    val cellSize = n.toFloat() / cells
    val random = java.util.Random(20261129L)
    val featureX = FloatArray(cells * cells) { random.nextFloat() }
    val featureY = FloatArray(cells * cells) { random.nextFloat() }
    val pixels = IntArray(n * n)
    for (y in 0 until n) {
        for (x in 0 until n) {
            val gridX = (x / cellSize).toInt()
            val gridY = (y / cellSize).toInt()
            var nearest = Float.MAX_VALUE
            var secondNearest = Float.MAX_VALUE
            for (offsetY in -1..1) {
                for (offsetX in -1..1) {
                    val wrappedX = ((gridX + offsetX) % cells + cells) % cells
                    val wrappedY = ((gridY + offsetY) % cells + cells) % cells
                    val index = wrappedY * cells + wrappedX
                    val dx = (gridX + offsetX + featureX[index]) * cellSize - x
                    val dy = (gridY + offsetY + featureY[index]) * cellSize - y
                    val distance = kotlin.math.sqrt(dx * dx + dy * dy)
                    if (distance < nearest) {
                        secondNearest = nearest
                        nearest = distance
                    } else if (distance < secondNearest) {
                        secondNearest = distance
                    }
                }
            }
            val edge = ((secondNearest - nearest) / cellSize).coerceIn(0f, 1f)
            val groove = 1f - kotlin.math.min(1f, edge / 0.22f)
            val dome = 1f - (nearest / (cellSize * 0.75f)).coerceIn(0f, 1f)
            val hash = (x * 73856093) xor (y * 19349663)
            val pore = if ((hash and 31) == 0) 9 else 0
            val gray = (0x25 + (dome * 15f).toInt() - (groove * 30f).toInt() - pore)
                .coerceIn(0, 255)
            pixels[y * n + x] =
                (0xFF shl 24) or (gray shl 16) or (gray shl 8) or (gray + 1).coerceAtMost(255)
        }
    }
    return android.graphics.Bitmap.createBitmap(
        pixels, n, n, android.graphics.Bitmap.Config.ARGB_8888
    ).asImageBitmap()
}

@Composable
private fun BoxWithConstraintsScope.Leather(leather: Painter?, lightUi: Boolean) {
    val shape = RoundedCornerShape(d(60f))
    val fallbackTile by produceState<ImageBitmap?>(null) {
        value = withContext(Dispatchers.Default) { buildLeatherTile() }
    }
    Box(
        r(1218f, 94f, 570f, 306f)
            .clip(shape)
            .drawWithCache {
                val vignette = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.Black.copy(alpha = if (lightUi) 0f else 0.14f)
                    ),
                    center = Offset(size.width * 0.50f, size.height * 0.46f),
                    radius = size.maxDimension * 0.78f
                )
                onDrawWithContent {
                    drawContent()
                    drawRect(vignette)
                    drawLine(
                        Color.White.copy(alpha = 0.11f),
                        Offset(18f, 1f),
                        Offset(size.width - 18f, 1f),
                        1.1f
                    )
                    drawLine(
                        Color.Black.copy(alpha = 0.22f),
                        Offset(18f, size.height - 1f),
                        Offset(size.width - 18f, size.height - 1f),
                        1.2f
                    )
                }
            }
            .border(1.dp, Color(0x33FFFFFF), shape)
    ) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(
                        if (lightUi) Color(0xFFE8EAEB) else Color(0xFF1D1D1E),
                        if (lightUi) Color(0xFFD1D5D7) else Color(0xFF151617),
                        if (lightUi) Color(0xFFB9BEC1) else Color(0xFF0D0D0E)
                    )
                )
            )
        )
        if (leather != null && !lightUi) {
            Image(leather, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        if (!lightUi) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.07f)))
        }
        // Real texture wins when supplied; otherwise use the generated grain above the dark layer.
        val tile = fallbackTile
        if (leather == null && tile != null && !lightUi) {
            Spacer(
                Modifier.fillMaxSize()
                    .drawWithCache {
                        val brush = ShaderBrush(
                            ImageShader(tile, TileMode.Repeated, TileMode.Repeated)
                        )
                        onDrawBehind { drawRect(brush) }
                    }
            )
        }
    }
}"""
        source = source.replace(oldLeather, proceduralLeather)
        check(source.contains("private fun buildLeatherTile(n: Int = 256)")) {
            "Procedural leather fallback helper was not generated."
        }
        check(source.contains("ImageShader(tile, TileMode.Repeated, TileMode.Repeated)")) {
            "Procedural leather fallback is not tiled seamlessly."
        }
        check(source.contains("produceState<ImageBitmap?>(null)")) {
            "Procedural leather tile must be created asynchronously and cached."
        }
        // 5.6.0 GÓI 1: one coordinate system for chassis, viewfinder, AF and right controls.
        val layoutCorrections = listOf(
            // Left body: 2576x1189 reference -> 1846x852 design canvas.
            "Offset(px(92f), py(24f)), Size(px(1072f), py(785f)), CornerRadius(px(72f))" to
                "Offset(px(102f), py(24f)), Size(px(1055f), py(789f)), CornerRadius(px(72f))",
            // Inner viewfinder bezel.
            "Offset(px(118f), py(49f)),\n    Size(px(922f), py(688f)),\n    CornerRadius(px(108f))" to
                "Offset(px(124f), py(56f)),\n    Size(px(918f), py(682f)),\n    CornerRadius(px(108f))",
            // Live image and its clipping now exactly follow the inner bezel. No arbitrary zoom.
            "r(129f, 60f, 900f, 680f).clip(RoundedCornerShape(d(97f))).graphicsLayer { scaleX = 1.04f; scaleY = 1.04f }" to
                "r(131f, 62f, 905f, 669f).clip(RoundedCornerShape(d(108f)))",
            "(129f + state.afX * 900f)" to "(131f + state.afX * 905f)",
            "(60f + state.afY * 680f)" to "(62f + state.afY * 669f)",
            "(129f + 900f * 0.5f)" to "(131f + 905f * 0.5f)",
            "(60f + 680f * 0.5f)" to "(62f + 669f * 0.5f)",
            // Right chassis frame and its edge highlights/shadows.
            "Offset(px(1199f), py(30f)),\n    Size(px(614f), py(785f))" to
                "Offset(px(1169f), py(30f)),\n    Size(px(665f), py(789f))",
            "Offset(px(1198f), py(28f)),\n    Size(px(614f), py(785f))" to
                "Offset(px(1168f), py(28f)),\n    Size(px(665f), py(789f))",
            "Offset(px(1197f), py(26f)),\n    Size(px(614f), py(785f))" to
                "Offset(px(1167f), py(26f)),\n    Size(px(665f), py(789f))",
            "Offset(px(1196f), py(24f)),\n    Size(px(614f), py(785f))" to
                "Offset(px(1166f), py(24f)),\n    Size(px(665f), py(789f))",
            "Offset(px(1200f), py(28f)),\n    Size(px(606f), py(777f))" to
                "Offset(px(1170f), py(28f)),\n    Size(px(657f), py(781f))",
            "Offset(px(1290f), py(26f)), Offset(px(1716f), py(26f))" to
                "Offset(px(1260f), py(26f)), Offset(px(1790f), py(26f))",
            "Offset(px(1198f), py(114f)), Offset(px(1198f), py(719f))" to
                "Offset(px(1168f), py(114f)), Offset(px(1168f), py(719f))",
            "Offset(px(1290f), py(807f)), Offset(px(1716f), py(807f))" to
                "Offset(px(1260f), py(811f)), Offset(px(1790f), py(811f))",
            "Offset(px(1808f), py(114f)), Offset(px(1808f), py(719f))" to
                "Offset(px(1829f), py(114f)), Offset(px(1829f), py(719f))",
            // Three side keys stay inside the left body and clear the bezel/frame.
            "r(1068f, 80f, 100f, 180f)" to "r(1056f, 113f, 78f, 83f)",
            "r(1068f, 274f, 100f, 180f)" to "r(1056f, 214f, 78f, 140f)",
            "r(1068f, 468f, 100f, 180f)" to "r(1056f, 386f, 78f, 169f)",
            // SS/ISO/K panel and its inner information window.
            "r(1218f, 94f, 570f, 306f)" to "r(1210f, 97f, 578f, 305f)",
            "r(1525f, 123f, 245f, 250f)" to "r(1535f, 132f, 214f, 241f)",
            // Model chip + Focus bar.
            "r(1218f, 405f, 150f, 42f)" to "r(1218f, 416f, 150f, 41f)",
            "r(1382f, 405f, 225f, 42f)" to "r(1382f, 416f, 225f, 41f)",
            "r(1390f, 405f, 210f, 20f)" to "r(1390f, 416f, 210f, 20f)",
            "r(1390f, 425f, 210f, 18f)" to "r(1390f, 437f, 210f, 18f)",
            // T/W and shutter: match the center, outer radius and vertical reference.
            "r(1630f, 417f, 150f, 155f)" to "r(1639f, 427f, 152f, 159f)",
            "r(1630f, 581f, 150f, 154f)" to "r(1639f, 594f, 152f, 159f)",
            "r(1290f, 502f, 244f, 244f)" to "r(1302f, 514f, 250f, 250f)"
        )
        for ((before, after) in layoutCorrections) {
            check(source.contains(before)) {
                "5.6.0 layout correction anchor is missing: ${before.take(120)}"
            }
            source = source.replace(before, after)
        }
        check(
            source.contains("r(131f, 62f, 905f, 669f)") &&
            source.contains("(131f + state.afX * 905f)") &&
            source.contains("(62f + state.afY * 669f)") &&
            source.contains("r(1056f, 113f, 78f, 83f)") &&
            source.contains("r(1056f, 214f, 78f, 140f)") &&
            source.contains("r(1056f, 386f, 78f, 169f)") &&
            source.contains("r(1302f, 514f, 250f, 250f)") &&
            !source.contains("scaleX = 1.04f; scaleY = 1.04f")
        ) {
            "5.6.0 GÓI 1 reference layout or AF geometry is incomplete."
        }


        check(
            source.contains("Offset(px(102f), py(24f))") &&
            source.contains("Size(px(1055f), py(789f))") &&
            source.contains("Offset(px(124f), py(56f))") &&
            source.contains("Size(px(918f), py(682f))") &&
            source.contains("Offset(px(1166f), py(24f))") &&
            source.contains("Size(px(665f), py(789f))")
        ) {
            "5.6.0 GÓI 1 frame/bezel bounds do not match the reference canvas."
        }
        val target = fuji320UiGeneratedSource.asFile
        target.parentFile.mkdirs()
        target.writeText(source, Charsets.UTF_8)
    }
}
// The generated CameraUi.kt is written into the regular main/java source tree before preBuild.

val shutterAudioBase64 = layout.projectDirectory.file("src/main/assets/fuji_mechanical_shutter_31.mp3.b64")
val shutterAudioResourceDirectory = layout.projectDirectory.dir("src/main/res/raw")
val shutterAudioResource = shutterAudioResourceDirectory.file("fuji_mechanical_shutter_31.mp3")

val generateFuji310ShutterAudio = tasks.register("generateFuji310ShutterAudio") {
    inputs.file(shutterAudioBase64)
    outputs.file(shutterAudioResource)
    doLast {
        val encoded = shutterAudioBase64.asFile.readText(Charsets.US_ASCII)
        val audioBytes = Base64.getMimeDecoder().decode(encoded)
        check(audioBytes.size > 2_000 && audioBytes.copyOfRange(0, 3).contentEquals("ID3".toByteArray())) {
            "Âm thanh màn trập 3.1.0 không phải MP3 hợp lệ."
        }
        shutterAudioResource.asFile.parentFile.mkdirs()
        shutterAudioResource.asFile.writeBytes(audioBytes)
    }
}

tasks.named("preBuild").configure {
    dependsOn(generateKk7FontResource, downloadSairaFontResources, generateFuji310ShutterAudio, generateFuji320ReferenceUi)
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
        optIn.add("androidx.camera.camera2.interop.ExperimentalCamera2Interop")
    }
}

dependencies {
    implementation("com.google.mlkit:face-detection:16.1.7")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:core:1.6.1")
    androidTestImplementation("androidx.test:rules:1.6.1")
    androidTestImplementation("androidx.test.uiautomator:uiautomator:2.3.0")
    val camerax = "1.6.2"
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.window:window:1.4.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("androidx.exifinterface:exifinterface:1.3.7")
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.camera:camera-core:$camerax")
    implementation("androidx.camera:camera-camera2:$camerax")
    implementation("androidx.camera:camera-lifecycle:$camerax")
    implementation("androidx.camera:camera-view:$camerax")
    implementation("androidx.camera:camera-video:$camerax")
    implementation("androidx.camera:camera-extensions:$camerax")
}
