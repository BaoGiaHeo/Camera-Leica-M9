package com.example.camui

import android.content.Context
import android.content.SharedPreferences

/**
 * Shared watermark preference policy.
 * The panel presents watermark as enabled by default; capture, preview, diagnostics
 * and final export must use the same fallback when no value has been stored.
 */
internal object WatermarkPreferences {
    const val KEY_ENABLED = "watermark_enabled"
    const val DEFAULT_ENABLED = true

    fun isEnabled(preferences: SharedPreferences): Boolean {
        val stored = if (preferences.contains(KEY_ENABLED)) {
            preferences.getBoolean(KEY_ENABLED, DEFAULT_ENABLED)
        } else null
        return resolveEnabled(stored)
    }

    fun isEnabled(context: Context): Boolean = isEnabled(
        context.getSharedPreferences("fujifilm_settings", Context.MODE_PRIVATE)
    )

    fun setEnabled(preferences: SharedPreferences, enabled: Boolean): Boolean =
        preferences.edit().putBoolean(KEY_ENABLED, enabled).commit()

    internal fun resolveEnabled(storedValue: Boolean?): Boolean =
        storedValue ?: DEFAULT_ENABLED
}
