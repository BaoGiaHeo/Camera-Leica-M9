package com.example.camui

import android.content.Context
import android.util.Log
import java.security.MessageDigest

/**
 * First-launch bootstrap for the complete licensed camera resource archive.
 *
 * The original ZIP is shipped as an uncompressed APK asset. It is hashed in one streaming
 * pass, then streamed directly into the existing hardened installer; no 313 MB temporary
 * archive copy is written to app storage.
 *
 * All four vendor groups are retained in app-private storage. The installer validates LUT
 * content and keeps prohibited HDR LUTs out of the active sRGB filter catalog. Vendor .so,
 * model and parameter files are packaged and retained but not loaded through unverified JNI.
 */
internal fun ensureBundledLicensedCameraAssetPackInstalled(
    context: Context
): LicensedCameraAssetPackImportResult? {
    val assetName = "licensed_camera_asset_pack.zip"
    val expectedBytes = 327_959_186L
    val expectedSha256 = "808e3ae3a173f954d1604ee21b3c4c3508d76d088c20a8be03da0c98518c92a0"
    val activeDirectory = java.io.File(context.filesDir, "licensed_camera_assets")
    val marker = java.io.File(activeDirectory, ".bundled_asset_pack_sha256")

    // The marker is written only after the hardened installer has validated the
    // complete archive and atomically published all four directories.
    if (marker.isFile &&
        runCatching { marker.readText(Charsets.US_ASCII).trim() == expectedSha256 }.getOrDefault(false) &&
        java.io.File(activeDirectory, "1_LUT/assets/cameralook/tone-22.lut").isFile &&
        java.io.File(activeDirectory, "3_XU_LY_BO_LOC").isDirectory &&
        java.io.File(activeDirectory, "4_WATERMARK/assets/watermarks").isDirectory
    ) {
        return null
    }

    val bundled = runCatching {
        context.assets.list("")?.contains(assetName) == true
    }.getOrDefault(false)
    if (!bundled) {
        Log.w("FUJI_ASSET_BOOTSTRAP", "Bundled licensed archive is not present in this build.")
        return null
    }

    val digest = MessageDigest.getInstance("SHA-256")
    var copiedBytes = 0L
    context.assets.open(assetName).buffered().use { input ->
        val buffer = ByteArray(128 * 1024)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            if (count == 0) continue
            copiedBytes += count
            require(copiedBytes <= 400L * 1024L * 1024L) {
                "Bundled camera asset archive exceeds the 400 MiB compressed safety limit."
            }
            digest.update(buffer, 0, count)
        }
    }

    require(copiedBytes == expectedBytes) {
        "Bundled camera asset archive size mismatch: expected $expectedBytes bytes, got $copiedBytes."
    }
    val actualSha256 = digest.digest().joinToString("") { byte ->
        "%02x".format(byte.toInt() and 0xFF)
    }
    require(actualSha256 == expectedSha256) {
        "Bundled camera asset archive SHA-256 mismatch; refusing to install incomplete assets."
    }

    val result = context.assets.open(assetName).use { input ->
        installLicensedCameraAssetPack(context, input)
    }
    check(activeDirectory.isDirectory) { "Licensed camera assets were not published." }
    marker.writeText(expectedSha256 + "\n", Charsets.US_ASCII)
    Log.i(
        "FUJI_ASSET_BOOTSTRAP",
        "BUNDLED_ASSET_INSTALL_READY files=${result.installedFiles} " +
            "pngLuts=${result.importedPngLuts} recipes=${result.cameraRecipeCount} " +
            "watermarks=${result.watermarkTemplateCount} vendorLibs=${result.processorLibraryCount} " +
            "models=${result.modelAssetCount} parameters=${result.parameterAssetCount} " +
            "expandedBytes=${result.expandedBytes}"
    )
    return result
}
