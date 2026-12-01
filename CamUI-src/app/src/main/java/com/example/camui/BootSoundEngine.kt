package com.example.camui

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/** Plays one user-selected boot clip and always releases its MediaPlayer. */
internal object BootSoundEngine {
    private const val TAG = "FUJI_BOOT_SOUND"
    private const val MAX_DURATION_MS = 5_000

    suspend fun play(context: Context, uriString: String?): Boolean {
        val safeUri = uriString?.takeIf { it.isNotBlank() }?.let(Uri::parse) ?: return false
        return suspendCancellableCoroutine { continuation ->
            val player = MediaPlayer()
            var released = false
            fun release() {
                if (released) return
                released = true
                runCatching { player.setOnPreparedListener(null) }
                runCatching { player.setOnCompletionListener(null) }
                runCatching { player.setOnErrorListener(null) }
                runCatching { player.release() }
            }
            fun finish(success: Boolean) {
                release()
                if (continuation.isActive) continuation.resume(success)
            }
            continuation.invokeOnCancellation { release() }
            try {
                player.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                player.setOnPreparedListener { prepared ->
                    if (!continuation.isActive) {
                        release()
                    } else if (prepared.duration !in 1..MAX_DURATION_MS) {
                        Log.w(TAG, "Selected boot clip exceeds 5 seconds or has unknown duration")
                        finish(false)
                    } else {
                        runCatching { prepared.start() }
                            .onFailure { Log.w(TAG, "Boot clip could not start", it); finish(false) }
                    }
                }
                player.setOnCompletionListener { finish(true) }
                player.setOnErrorListener { _, what, extra ->
                    Log.w(TAG, "Boot audio playback error what=$what extra=$extra")
                    finish(false)
                    true
                }
                player.setDataSource(context.applicationContext, safeUri)
                player.prepareAsync()
            } catch (failure: Throwable) {
                Log.w(TAG, "Could not prepare selected boot clip", failure)
                finish(false)
            }
        }
    }
}
