package com.example.camui

import android.content.Context
import android.os.SystemClock
import android.util.Log
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Bounded app-private diagnostics for high-resolution photo output.
 *
 * Records stage names and error details only: image bytes, EXIF, file URIs and photo
 * metadata are deliberately excluded. This is separate from Nova-engine diagnostics
 * because the tiled PhotoOutput path is also used by ordinary JPEG captures.
 */
internal object PhotoOutputDiagnostics {
    private const val DIRECTORY = "photo_output_diagnostics"
    private const val CURRENT_FILE = "photo_output.log"
    private const val BACKUP_FILE = "photo_output.log.1"
    private const val MAX_BYTES = 512L * 1024L
    private const val MAX_DETAIL_CHARS = 8_000
    private val lock = Any()

    fun record(
        context: Context,
        event: String,
        details: String,
        failure: Throwable? = null
    ) {
        val safeEvent = event.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(80)
            .ifBlank { "PHOTO_OUTPUT_EVENT" }
        if (!BuildConfig.DEVELOPER_LOG_ENABLED) {
            Log.w("FUJI_PHOTO_OUTPUT", "event=$safeEvent $details", failure)
            return
        }
        runCatching {
            val directory = File(context.applicationContext.filesDir, DIRECTORY)
            if (!directory.exists() && !directory.mkdirs()) {
                error("Could not create PhotoOutput diagnostics directory")
            }
            val file = File(directory, CURRENT_FILE)
            val now = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS Z", Locale.US).format(Date())
            val thread = Thread.currentThread()
            val entry = buildString {
                appendLine("[$now] [$safeEvent] thread=${thread.name}#${thread.id} elapsedMs=${SystemClock.elapsedRealtime()}")
                appendLine(details.take(MAX_DETAIL_CHARS))
                if (failure != null) {
                    val trace = StringWriter().also { failure.printStackTrace(PrintWriter(it)) }.toString()
                    appendLine("EXCEPTION:")
                    appendLine(trace.take(MAX_DETAIL_CHARS))
                }
                appendLine()
            }
            synchronized(lock) {
                file.appendText(entry, Charsets.UTF_8)
                if (file.length() > MAX_BYTES) {
                    val backup = File(directory, BACKUP_FILE)
                    if (backup.exists() && !backup.delete()) {
                        Log.w("FUJI_PHOTO_OUTPUT", "Could not remove previous PhotoOutput diagnostics backup")
                    }
                    if (!file.renameTo(backup)) {
                        // Keep the current log bounded even when a provider/filesystem prevents rename.
                        val retained = file.readText(Charsets.UTF_8).takeLast((MAX_BYTES / 2).toInt())
                        file.writeText(retained, Charsets.UTF_8)
                    }
                }
            }
        }.onFailure {
            Log.e("FUJI_PHOTO_OUTPUT", "Could not persist PhotoOutput event=$safeEvent", it)
        }
    }

    fun read(context: Context): String {
        if (!BuildConfig.DEVELOPER_LOG_ENABLED) {
            return "PhotoOutput diagnostics are available in Developer logging builds only."
        }
        return runCatching {
            val directory = File(context.applicationContext.filesDir, DIRECTORY)
            listOf(File(directory, BACKUP_FILE), File(directory, CURRENT_FILE))
                .filter { it.isFile && it.length() > 0L }
                .joinToString("\n") { it.readText(Charsets.UTF_8) }
                .ifBlank { "No PhotoOutput events have been recorded." }
        }.getOrElse {
            "Could not read PhotoOutput diagnostics: ${it.javaClass.simpleName}: ${it.message}"
        }
    }

    fun clear(context: Context): Boolean {
        if (!BuildConfig.DEVELOPER_LOG_ENABLED) return false
        return runCatching {
            val directory = File(context.applicationContext.filesDir, DIRECTORY)
            val current = File(directory, CURRENT_FILE)
            val backup = File(directory, BACKUP_FILE)
            (!current.exists() || current.delete()) && (!backup.exists() || backup.delete())
        }.getOrDefault(false)
    }
}
