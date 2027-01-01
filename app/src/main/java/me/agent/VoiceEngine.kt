package me.agent

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

/** Optional Arabic offline speech recognition. Model is downloaded and unpacked once. */
object VoiceEngine {
    interface Callback { fun done(text: String?, error: String?) }

    @Volatile private var model: Model? = null
    @Volatile private var service: SpeechService? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    @JvmStatic fun isLoaded(): Boolean = model != null

    @JvmStatic fun loadExisting(outputPath: String, callback: Callback) {
        scope.launch {
            try {
                val directory = File(outputPath)
                require(File(directory, "am/final.mdl").isFile) { "نموذج الصوت غير موجود أو غير مكتمل" }
                val loaded = withContext(Dispatchers.IO) { Model(directory.absolutePath) }
                model?.close()
                model = loaded
                callback.done(null, null)
            } catch (t: Throwable) {
                callback.done(null, t.message ?: "تعذر تحميل نموذج الصوت")
            }
        }
    }

    @JvmStatic fun prepare(zipPath: String, outputPath: String, callback: Callback) {
        scope.launch {
            try {
                val destination = File(outputPath)
                withContext(Dispatchers.IO) {
                    if (!File(destination, "am/final.mdl").isFile) {
                        destination.deleteRecursively()
                        destination.mkdirs()
                        val root = destination.canonicalPath + File.separator
                        ZipInputStream(BufferedInputStream(FileInputStream(zipPath))).use { zip ->
                            while (true) {
                                val entry = zip.nextEntry ?: break
                                val name = entry.name.replace('\\', '/')
                                val slash = name.indexOf('/')
                                val relative = if (slash >= 0) name.substring(slash + 1) else name
                                if (relative.isNotEmpty()) {
                                    val target = File(destination, relative)
                                    require(target.canonicalPath.startsWith(root)) { "مسار غير آمن داخل ملف النموذج" }
                                    if (entry.isDirectory) target.mkdirs() else {
                                        target.parentFile?.mkdirs()
                                        FileOutputStream(target).use { out -> zip.copyTo(out) }
                                    }
                                }
                                zip.closeEntry()
                            }
                        }
                    }
                    require(File(destination, "am/final.mdl").isFile) { "ملف نموذج الصوت غير مكتمل" }
                }
                val loaded = withContext(Dispatchers.IO) { Model(destination.absolutePath) }
                model?.close()
                model = loaded
                File(zipPath).delete()
                callback.done(null, null)
            } catch (t: Throwable) {
                callback.done(null, t.message ?: "تعذر تجهيز نموذج الصوت")
            }
        }
    }

    @JvmStatic fun start(callback: Callback) {
        val current = model
        if (current == null) {
            callback.done(null, "جهّز نموذج الصوت العربي أولاً")
            return
        }
        scope.launch {
            try {
                stop()
                val recognizer = withContext(Dispatchers.IO) { Recognizer(current, 16000.0f) }
                val speech = SpeechService(recognizer, 16000.0f)
                service = speech
                speech.startListening(object : RecognitionListener {
                    // Ignore interim hypotheses; only append finalized utterances to avoid duplicates.
                    override fun onResult(hypothesis: String?) {}
                    override fun onFinalResult(hypothesis: String?) = deliver(hypothesis, callback)
                    override fun onPartialResult(hypothesis: String?) {}
                    override fun onError(exception: Exception?) {
                        callback.done(null, exception?.message ?: "تعذر التعرف على الصوت")
                    }
                    override fun onTimeout() { stop() }
                })
            } catch (t: Throwable) {
                callback.done(null, t.message ?: "تعذر بدء الاستماع")
            }
        }
    }

    private fun deliver(hypothesis: String?, callback: Callback) {
        try {
            val text = JSONObject(hypothesis ?: "{}").optString("text").trim()
            if (text.isNotEmpty()) callback.done(text, null)
        } catch (_: Exception) {}
    }

    @JvmStatic fun stop() {
        try { service?.stop() } catch (_: Exception) {}
        try { service?.shutdown() } catch (_: Exception) {}
        service = null
    }
}
