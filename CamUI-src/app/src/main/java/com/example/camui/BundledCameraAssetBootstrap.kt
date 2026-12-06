package com.example.camui

import android.content.Context
import android.net.Uri
import android.util.Log
import java.io.File
import java.security.MessageDigest

/**
 * First-launch bootstrap for the complete licensed camera resource archive.
 *
 * The original ZIP is shipped as an uncompressed APK asset. On first launch it is copied
 * to cache and passed through the same hardened installer used by the manual importer.
 * All four vendor groups are retained in app-private storage. The existing installer
 * independently validates LUT content and excludes HDR LUTs from the active sRGB catalog.
 *
 * Vendor .so/model/parameter files are packaged and retained as research assets only;
 * this bootstrap deliberately does not load unverified JNI entry points.
 */
internal fun ensureBundledLicensedCameraAssetPackInstalled(
    context: Context
): LicensedCameraAssetPackImportResult? {
    val assetName = "licensed_camera_asset_pack.zip"
    val expectedBytes = 327_959_186L
    val expectedSha256 = "808e3ae3a173f954d1604ee21b3c4c3508d76d088c20a8be03da0c98518c92a0"
    val activeDirectory = File(context.filesDir, "licensed_camera_assets")
    val marker = File(activeDirectory, ".bundled_asset_pack_sha256")

    // The marker is written only after the existing atomic installer has validated the
    // entire archive and published all four directories.
    if (marker.isFile &&
        runCatching { marker.readText(Charsets.US_ASCII).trim() == expectedSha256 }.getOrDefault(false) &&
        File(activeDirectory, "1_LUT/assets/cameralook/tone-22.lut").isFile &&
        File(activeDirectory, "3_XU_LY_BO_LOC").isDirectory &&
        File(activeDirectory, "4_WATERMARK/assets/watermarks").isDirectory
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

    val stagedZip = File(context.cacheDir, "licensed_camera_asset_pack.bootstrap.zip")
    try {
        val digest = MessageDigest.getInstance("SHA-256")
        var copiedBytes = 0L
        context.assets.open(assetName).buffered().use { input ->
            stagedZip.outputStream().buffered().use { output ->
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
                    output.write(buffer, 0, count)
                }
                output.flush()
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

        val result = installLicensedCameraAssetPack(context, Uri.fromFile(stagedZip))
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
    } finally {
        runCatching { stagedZip.delete() }
    }
}
