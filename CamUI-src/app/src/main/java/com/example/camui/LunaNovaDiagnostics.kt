package com.example.camui

import android.content.Context
import android.os.Build
import android.os.SystemClock
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Bounded, app-private Luna Nova diagnostics. No photo bytes, image pixels, or external
 * identifiers are written. Entries are retained only inside the app's private files dir.
 */
internal object LunaNovaDiagnostics {
    private const val DIRECTORY = "developer_logs"
    private const val CURRENT_FILE = "lunanova_working.log"
    private const val BACKUP_FILE = "lunanova_working.log.1"
    private const val MAX_BYTES = 512L * 1024L
    private const val MAX_EXCEPTION_CHARS = 24_000
    private val lock = Any()

    fun initialize(context: Context) {
        record(
            context,
            "APP_START",
            "version=${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}); " +
                "device=${Build.MANUFACTURER} ${Build.MODEL}; androidSdk=${Build.VERSION.SDK_INT}"
        )
    }

    fun record(
        context: Context,
        event: String,
        details: String,
        failure: Throwable? = null
    ) {
        if (!BuildConfig.DEVELOPER_LOG_ENABLED) return
        appendEntry(context, event, details, failure)
    }

    /**
     * Failures are always retained in normal app builds. This is deliberately
     * independent of Developer logging: a failed Nova capture must explain which
     * stage failed and preserve the throwable/cause chain for the user to share.
     */
    fun recordFailure(
        context: Context,
        event: String,
        details: String,
        failure: Throwable
    ) {
        appendEntry(context, event, details, failure)
    }

    private fun appendEntry(
        context: Context,
        event: String,
        details: String,
        failure: Throwable?
    ) {
        runCatching {
            val directory = File(context.applicationContext.filesDir, DIRECTORY)
            if (!directory.exists() && !directory.mkdirs()) {
                error("Could not create Luna Nova diagnostics directory: ${directory.absolutePath}")
            }
            val file = File(directory, CURRENT_FILE)
            val now = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS Z", Locale.US).format(Date())
            val thread = Thread.currentThread()
            val entry = buildString {
                appendLine("[$now] [$event] thread=${thread.name}#${thread.id} elapsedMs=${SystemClock.elapsedRealtime()}")
                appendLine("appVersion=${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}); device=${Build.MANUFACTURER} ${Build.MODEL}; androidSdk=${Build.VERSION.SDK_INT}")
                appendLine(details.take(10_000))
                if (failure != null) {
                    val trace = StringWriter().also { writer ->
                        failure.printStackTrace(PrintWriter(writer))
                    }.toString()
                    appendLine("EXCEPTION / CAUSE CHAIN:")
                    appendLine(trace.take(MAX_EXCEPTION_CHARS))
                }
                appendLine()
            }
            synchronized(lock) {
                file.appendText(entry, Charsets.UTF_8)
                if (file.length() > MAX_BYTES) {
                    val backup = File(directory, BACKUP_FILE)
                    if (backup.exists() && !backup.delete()) {
                        error("Could not rotate previous Luna Nova log backup.")
                    }
                    if (!file.renameTo(backup)) {
                        error("Could not rotate Luna Nova diagnostics log.")
                    }
                }
            }
        }.onFailure {
            android.util.Log.e("FUJI_LUNANOVA", "Could not persist diagnostics event=$event", it)
        }
    }

    fun read(context: Context): String {
        if (!BuildConfig.DEVELOPER_LOG_ENABLED) {
            return "Luna Nova Working LOG is available in Developer logging builds only."
        }
        return runCatching {
            val directory = File(context.applicationContext.filesDir, DIRECTORY)
            listOf(File(directory, BACKUP_FILE), File(directory, CURRENT_FILE))
                .filter { it.isFile && it.length() > 0L }
                .joinToString("\n") { it.readText(Charsets.UTF_8) }
                .ifBlank { "No Luna Nova events have been recorded." }
        }.getOrElse {
            "Could not read Luna Nova LOG: ${it.javaClass.simpleName}: ${it.message}"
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
