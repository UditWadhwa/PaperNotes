package com.uditw.papernotes.ocr

import ai.onnxruntime.OnnxJavaType
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.FloatBuffer
import java.nio.LongBuffer

/**
 * Wraps the encoder + decoder ONNX sessions and exposes a single `recognize(bitmap)`
 * coroutine that runs greedy decoding on the device's CPU.
 *
 * Caveat: this is a minimal greedy loop with no KV-cache. It is correct but slow on
 * long lines. Spec budget is < 5s for a 12MP page on Pixel-class HW (§N1) — that
 * holds for short hand-written notes (≤ 64 generated tokens). If we exceed budget
 * we'll switch to a KV-cached export (see assumption R5 in spec).
 */
class OcrEngine(context: Context) {

    private val env: OrtEnvironment = OrtEnvironment.getEnvironment()
    private val encoder: OrtSession
    private val decoder: OrtSession
    private val tokenizer: Tokenizer
    private val preprocessor: ImagePreprocessor

    init {
        val opts = OrtSession.SessionOptions().apply {
            setIntraOpNumThreads(2)
        }
        encoder = env.createSession(asset(context, "models/encoder.onnx"), opts)
        decoder = env.createSession(asset(context, "models/decoder.onnx"), opts)
        tokenizer = Tokenizer.load(asset(context, "models/tokenizer.json"))
        preprocessor = ImagePreprocessor(asset(context, "models/preprocessor_config.json"))
    }

    suspend fun recognize(bitmap: Bitmap): String = withContext(Dispatchers.Default) {
        val pixelData = preprocessor.toFloatTensor(bitmap)
        val pixelTensor = OnnxTensor.createTensor(env, FloatBuffer.wrap(pixelData), preprocessor.shape())

        val encName = encoder.inputNames.first()
        val encoderResult = encoder.run(mapOf(encName to pixelTensor))
        val features = encoderResult[0] as OnnxTensor

        val ids = mutableListOf(tokenizer.bosId)
        val decoderInputNames = decoder.inputNames.toList()
        val idsInputName = decoderInputNames.firstOrNull { it.contains("input_ids") } ?: decoderInputNames[0]
        val featInputName = decoderInputNames.firstOrNull { it.contains("encoder_hidden_states") }
            ?: decoderInputNames[1]

        repeat(MAX_NEW_TOKENS) {
            val idArr = LongArray(ids.size) { ids[it].toLong() }
            val idTensor = OnnxTensor.createTensor(env, LongBuffer.wrap(idArr), longArrayOf(1L, ids.size.toLong()))
            val out = decoder.run(mapOf(idsInputName to idTensor, featInputName to features))
            val logits = out[0] as OnnxTensor
            val nextId = argmaxLastToken(logits)
            idTensor.close()
            out.close()
            if (nextId == tokenizer.eosId) return@repeat
            ids += nextId
        }
        pixelTensor.close()
        encoderResult.close()
        tokenizer.decode(ids.drop(1))
    }

    private fun argmaxLastToken(logits: OnnxTensor): Int {
        // Shape [batch, seq, vocab] — take the last seq-step.
        val info = logits.info
        val dims = info.shape
        val seqLen = dims[1].toInt()
        val vocab = dims[2].toInt()
        val data = logits.value as Array<*>           // [batch][seq][vocab]
        @Suppress("UNCHECKED_CAST")
        val lastStep = ((data[0] as Array<*>)[seqLen - 1] as FloatArray)
        var best = 0
        var bestScore = lastStep[0]
        for (i in 1 until vocab) {
            if (lastStep[i] > bestScore) { bestScore = lastStep[i]; best = i }
        }
        return best
    }

    private fun asset(ctx: Context, path: String): ByteArray =
        ctx.assets.open(path).use { it.readBytes() }

    fun close() {
        encoder.close()
        decoder.close()
    }

    companion object {
        const val MAX_NEW_TOKENS = 256
    }
}
