package com.uditw.papernotes.ocr

import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import org.json.JSONObject
import java.io.InputStream

/**
 * Reads `preprocessor_config.json` (the HuggingFace image-processor config) and
 * produces the float32 NCHW tensor the encoder expects: shape [1, 3, H, W].
 *
 * For TrOCR, H = W = 384 and normalization matches ImageNet defaults.
 */
class ImagePreprocessor(configJson: ByteArray) {

    private val height: Int
    private val width: Int
    private val mean: FloatArray
    private val std: FloatArray
    private val rescale: Float

    init {
        val cfg = JSONObject(String(configJson, Charsets.UTF_8))
        val size = cfg.optJSONObject("size")
        height = size?.optInt("height", 384) ?: 384
        width  = size?.optInt("width", 384)  ?: 384
        rescale = cfg.optDouble("rescale_factor", 1.0 / 255.0).toFloat()

        val m = cfg.optJSONArray("image_mean")
        mean = if (m != null) FloatArray(m.length()) { m.getDouble(it).toFloat() }
               else floatArrayOf(0.5f, 0.5f, 0.5f)
        val s = cfg.optJSONArray("image_std")
        std = if (s != null) FloatArray(s.length()) { s.getDouble(it).toFloat() }
              else floatArrayOf(0.5f, 0.5f, 0.5f)
    }

    /**
     * Apply EXIF rotation, resize to [width x height], normalize, and return as NCHW float32.
     * Returned shape: [1, 3, height, width].
     */
    fun toFloatTensor(rawBitmap: Bitmap, exifStream: InputStream? = null): FloatArray {
        val rotated = if (exifStream != null) applyExifRotation(rawBitmap, exifStream) else rawBitmap
        val scaled = Bitmap.createScaledBitmap(rotated, width, height, true)

        val pixels = IntArray(width * height)
        scaled.getPixels(pixels, 0, width, 0, 0, width, height)

        val out = FloatArray(3 * height * width)
        val planeSize = height * width
        for (i in 0 until planeSize) {
            val px = pixels[i]
            val r = ((px shr 16) and 0xFF) * rescale
            val g = ((px shr 8) and 0xFF) * rescale
            val b = (px and 0xFF) * rescale
            out[i] = (r - mean[0]) / std[0]
            out[planeSize + i] = (g - mean[1]) / std[1]
            out[2 * planeSize + i] = (b - mean[2]) / std[2]
        }
        return out
    }

    fun shape(): LongArray = longArrayOf(1L, 3L, height.toLong(), width.toLong())

    private fun applyExifRotation(bm: Bitmap, exifStream: InputStream): Bitmap {
        val exif = runCatching { ExifInterface(exifStream) }.getOrNull() ?: return bm
        val orientation = exif.getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL
        )
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            else -> return bm
        }
        return Bitmap.createBitmap(bm, 0, 0, bm.width, bm.height, matrix, true)
    }
}
