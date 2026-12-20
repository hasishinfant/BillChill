package com.billchill.app

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.billchill.core.Constraints
import com.billchill.core.KeywordParser
import com.billchill.core.LlmUnderstanding
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

/**
 * Runs a small language model on the phone with MediaPipe. The model file is not in the APK (it is about
 * 550 MB) and the app has no network permission, so the user imports it from storage once.
 * Any failure (no file, out of memory, slow, unusable reply) falls back to the keyword parser.
 */
object LlmEngine {
    const val MODEL_NAME = "Qwen2.5-0.5B-Instruct (on this phone)"
    private const val FILE = "model.task"
    private const val TIMEOUT_MS = 20_000L

    var status by mutableStateOf("No model imported. The keyword parser is used.")
        private set
    var lastMillis by mutableStateOf<Long?>(null)
        private set

    private var engine: LlmInference? = null
    private val lock = Mutex()

    fun file(ctx: Context) = File(ctx.filesDir, FILE)
    fun installed(ctx: Context) = file(ctx).let { it.exists() && it.length() > 1_000_000 }

    fun refresh(ctx: Context) {
        status = when {
            engine != null -> "Model loaded. Requests are read by the model first, then checked against the keyword parser."
            installed(ctx) -> "Model imported (${file(ctx).length() / 1_000_000} MB). It loads on the first request."
            else -> "No model imported. The keyword parser is used."
        }
    }

    /** Copies the chosen file into app storage. Returns an error message, or null on success. */
    suspend fun import(ctx: Context, uri: Uri, onProgress: (Int) -> Unit): String? = withContext(Dispatchers.IO) {
        try {
            val total = ctx.contentResolver.openFileDescriptor(uri, "r")?.use { it.statSize } ?: -1L
            val tmp = File(ctx.filesDir, "$FILE.part")
            ctx.contentResolver.openInputStream(uri)!!.use { input ->
                tmp.outputStream().use { out ->
                    val buf = ByteArray(1 shl 20); var done = 0L; var n: Int
                    while (input.read(buf).also { n = it } > 0) {
                        out.write(buf, 0, n); done += n
                        if (total > 0) onProgress((done * 100 / total).toInt())
                    }
                }
            }
            close(); file(ctx).delete()
            if (!tmp.renameTo(file(ctx))) return@withContext "Could not save the model file."
            null
        } catch (e: Exception) { "Import failed: ${e.message}" }
    }

    fun remove(ctx: Context) { close(); file(ctx).delete(); refresh(ctx) }

    private fun close() { try { engine?.close() } catch (_: Throwable) {}; engine = null }

    /** The model's constraints for a request, or null if there is no usable answer. */
    private suspend fun ask(ctx: Context, text: String): Constraints? = lock.withLock {
        withContext(Dispatchers.Default) {
            try {
                if (!installed(ctx)) return@withContext null
                val e = engine ?: LlmInference.createFromOptions(
                    ctx, LlmInference.LlmInferenceOptions.builder().setModelPath(file(ctx).absolutePath).setMaxTokens(1024).build(),
                ).also { engine = it }
                val t0 = System.currentTimeMillis()
                val reply = withTimeoutOrNull(TIMEOUT_MS) { e.generateResponse(LlmUnderstanding.qwenPrompt(text)) }
                lastMillis = System.currentTimeMillis() - t0
                if (reply == null) { status = "The model was too slow, so the keyword parser answered."; null }
                else LlmUnderstanding.parseReply(reply)
            } catch (t: Throwable) {
                close(); status = "The model could not run (${t.javaClass.simpleName}). The keyword parser is used."
                null
            }
        }
    }

    /** Model first, keyword parser as the check and the fallback. */
    fun understander(ctx: Context) = Understander { text ->
        val parser = KeywordParser.parse(text)
        val llm = if (installed(ctx)) ask(ctx, text) else null
        if (llm != null) refresh(ctx)
        val merged = LlmUnderstanding.merge(llm, parser)
        merged to (if (llm != null) "on-device model ($MODEL_NAME) checked by the keyword parser" else "keyword parser (on the phone)")
    }
}
