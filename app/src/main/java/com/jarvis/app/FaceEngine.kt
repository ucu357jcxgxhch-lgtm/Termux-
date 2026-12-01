package com.jarvis.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.PointF
import android.media.FaceDetector
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

// चेहरा पहचान: फ़ोन का अपना FaceDetector चेहरा ढूँढता है, FaceNet उसकी "छाप" (संख्याएँ) बनाता है
// फोटो कहीं नहीं भेजी जाती, सिर्फ़ संख्याएँ फ़ोन में रखी जाती हैं।
class FaceEngine(private val ctx: Context) {

    private var interp: Interpreter? = null
    private var inW = 160
    private var inH = 160
    private var outN = 128

    // ठीक हो तो null, वरना गड़बड़ का संदेश
    @Synchronized
    fun load(): String? {
        if (interp != null) return null
        val f = ModelStore.faceFile(ctx) ?: return "चेहरे का मॉडल ऐप में नहीं मिला"
        return try {
            val map = RandomAccessFile(f, "r").use { raf ->
                raf.channel.map(FileChannel.MapMode.READ_ONLY, 0, f.length())
            }
            val ip = Interpreter(map)

            val inShape = ip.getInputTensor(0).shape()
            if (inShape.size == 4) {
                inH = inShape[1]
                inW = inShape[2]
            }
            if (ip.getInputTensor(0).dataType() != DataType.FLOAT32) {
                ip.close()
                return "चेहरे के मॉडल का रूप अलग है (float नहीं)"
            }
            val outShape = ip.getOutputTensor(0).shape()
            outN = outShape[outShape.size - 1]

            interp = ip
            JarvisBus.faceReady = true
            null
        } catch (e: Throwable) {
            "चेहरे का मॉडल खुला नहीं: " + (e.message ?: e.javaClass.simpleName)
        }
    }

    // चेहरा न दिखे तो null
    @Synchronized
    fun embed(src: Bitmap): FloatArray? {
        val ip = interp ?: return null
        val face = cropFace(src) ?: return null
        val scaled = Bitmap.createScaledBitmap(face, inW, inH, true)

        val px = IntArray(inW * inH)
        scaled.getPixels(px, 0, inW, 0, 0, inW, inH)

        val n = px.size * 3
        val f = FloatArray(n)
        var sum = 0.0
        for (i in px.indices) {
            val p = px[i]
            val r = ((p shr 16) and 255).toFloat()
            val g = ((p shr 8) and 255).toFloat()
            val b = (p and 255).toFloat()
            f[i * 3] = r
            f[i * 3 + 1] = g
            f[i * 3 + 2] = b
            sum += r + g + b
        }
        val mean = sum / n
        var sq = 0.0
        for (v in f) sq += (v - mean) * (v - mean)
        val std = max(sqrt(sq / n), 1.0 / sqrt(n.toDouble()))

        val bb = ByteBuffer.allocateDirect(n * 4).order(ByteOrder.nativeOrder())
        for (v in f) bb.putFloat(((v - mean) / std).toFloat())
        bb.rewind()

        val out = Array(1) { FloatArray(outN) }
        ip.run(bb, out)
        return AudioUtil.l2(out[0])
    }

    @Synchronized
    fun close() {
        try {
            interp?.close()
        } catch (e: Exception) {
        }
        interp = null
    }

    // ---- चेहरा काटना ----

    private fun cropFace(src: Bitmap): Bitmap? {
        val maxW = 480
        val scale = if (src.width > maxW) maxW.toFloat() / src.width else 1f
        var w = (src.width * scale).toInt()
        val h = (src.height * scale).toInt()
        if (w % 2 == 1) w -= 1
        if (w < 40 || h < 40) return null

        val base = Bitmap.createScaledBitmap(src, w, h, true)

        // FaceDetector सीधे खड़े चेहरे ही ढूँढता है, इसलिए कुछ घुमाव आज़माते हैं
        for (deg in intArrayOf(0, 90, 270)) {
            val bmp = if (deg == 0) base else rotate(base, deg)
            val r = detectAndCrop(bmp)
            if (r != null) return r
        }
        return null
    }

    private fun detectAndCrop(input: Bitmap): Bitmap? {
        // FaceDetector को चौड़ाई सम (even) चाहिए
        val bmp = if (input.width % 2 == 1) {
            Bitmap.createBitmap(input, 0, 0, input.width - 1, input.height)
        } else {
            input
        }

        val b565 = bmp.copy(Bitmap.Config.RGB_565, false) ?: return null
        val faces = arrayOfNulls<FaceDetector.Face>(1)
        val n = FaceDetector(b565.width, b565.height, 1).findFaces(b565, faces)
        val face = faces[0]
        if (n < 1 || face == null) return null

        val mid = PointF()
        face.getMidPoint(mid)
        val eyes = face.eyesDistance()
        if (eyes < 8f) return null

        val cx = mid.x
        val cy = mid.y + eyes * 0.35f
        val half = eyes * 1.55f

        val left = max(0, (cx - half).toInt())
        val top = max(0, (cy - half).toInt())
        val right = min(bmp.width, (cx + half).toInt())
        val bottom = min(bmp.height, (cy + half).toInt())
        if (right - left < 20 || bottom - top < 20) return null

        return Bitmap.createBitmap(bmp, left, top, right - left, bottom - top)
    }

    private fun rotate(b: Bitmap, deg: Int): Bitmap {
        val m = Matrix()
        m.postRotate(deg.toFloat())
        return Bitmap.createBitmap(b, 0, 0, b.width, b.height, m, true)
    }
}
