package org.fcitx.fcitx5.android.input.handwriting

import android.content.Context
import java.io.File
import java.security.MessageDigest

/** On-device, single-character stroke recognition. No network or text history. */
object HandwritingRecognizer {
    const val MODEL_SIZE = 26834816L
    private const val MODEL_SHA256 = "e16153d1ff267cd479aea260d6f71a3edda8b4ba06db2d121513adda65a4449e"
    private const val ASSET = "handwriting/handwriting-zh_CN.model"
    private var validatedModel: File? = null

    init { System.loadLibrary("handwriting-jni") }

    @Synchronized
    private fun modelFile(context: Context): File {
        validatedModel?.let { if (it.isFile && it.length() == MODEL_SIZE) return it }
        val dir = File(context.cacheDir, "handwriting").apply { mkdirs() }
        val model = File(dir, "tegaki-zh-cn-0.3.model")
        fun valid(file: File): Boolean {
            if (!file.isFile || file.length() != MODEL_SIZE) return false
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { stream ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val count = stream.read(buffer)
                    if (count < 0) break
                    digest.update(buffer, 0, count)
                }
            }
            val hex = digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }
            return hex == MODEL_SHA256
        }
        if (!valid(model)) {
            val tmp = File(dir, "model.tmp")
            try {
                context.assets.open(ASSET).use { input ->
                    tmp.outputStream().use { input.copyTo(it) }
                }
                check(valid(tmp)) { "Invalid bundled handwriting model" }
                if (model.exists()) check(model.delete())
                check(tmp.renameTo(model)) { "Cannot install handwriting model" }
            } finally {
                tmp.delete()
            }
        }
        validatedModel = model
        return model
    }

    /** Packed triples of stroke index, x, y in a 1000x1000 coordinate system. */
    fun recognize(context: Context, points: IntArray): List<String> {
        require(points.isNotEmpty() && points.size % 3 == 0 && points.size <= 4096 * 3)
        return recognizeNative(modelFile(context).absolutePath, points)
            .filter { it.isNotBlank() }.distinct()
    }

    private external fun recognizeNative(modelPath: String, points: IntArray): Array<String>
}
