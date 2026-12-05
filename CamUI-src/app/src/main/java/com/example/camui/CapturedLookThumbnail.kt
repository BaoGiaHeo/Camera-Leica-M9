package com.example.camui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Fast first-frame UI result. The exact same LUT/pixel transform is used, but only on a
 * small preview bitmap. The source MediaStore JPEG remains pending until final verification.
 */
internal suspend fun createCapturedLookThumbnail(
    context: Context,
    uri: Uri,
    filterPreset: String,
    maxDimension: Int = 240
): Bitmap? = withContext(Dispatchers.IO) {
    val source = runCatching {
        decodeUprightBitmap(context, uri, maxDimension = maxDimension)
    }.getOrNull() ?: return@withContext null
    if (filterPreset.equals("None", ignoreCase = true)) return@withContext source
    val filtered = runCatching {
        renderCameraLookPreview(context, source, filterPreset, maxDimension)
    }.getOrNull()
    if (filtered !== source && !source.isRecycled) source.recycle()
    filtered
}
