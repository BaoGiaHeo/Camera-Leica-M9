package com.example.camui

import android.util.Log
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlin.coroutines.CoroutineContext

/** App-process scope for post-capture work that must outlive the CameraScreen composition. */
internal object CameraPostProcessingScope : CoroutineScope {
    private val job = SupervisorJob()
    private val diagnosticsHandler = CoroutineExceptionHandler { _, failure ->
        Log.e("FUJI_CAPTURE", "Unhandled post-capture processing failure", failure)
        CrashContextDiagnostics.recordUiEvent(
            "POST_CAPTURE_UNHANDLED ${failure.javaClass.simpleName}: ${failure.message.orEmpty()}"
        )
    }
    override val coroutineContext: CoroutineContext = job + Dispatchers.IO + diagnosticsHandler
}
