package com.jarvis.app

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.min
import kotlin.math.sqrt

// आवाज़ के छोटे औज़ार: WAV बनाना, ज़ोर नापना, आवाज़ की दूरी निकालना
object AudioUtil {

    const val RATE = 16000

    // 16-bit mono PCM से WAV बाइट्स बनाओ
    fun wav(pcm: ShortArray, len: Int, rate: Int = RATE): ByteArray {
        val dataLen = len * 2
        val buf = ByteBuffer.allocate(44 + dataLen).order(ByteOrder.LITTLE_ENDIAN)
        buf.put("RIFF".toByteArray())
        buf.putInt(36 + dataLen)
        buf.put("WAVE".toByteArray())
        buf.put("fmt ".toByteArray())
        buf.putInt(16)
        buf.putShort(1)
        buf.putShort(1)
        buf.putInt(rate)
        buf.putInt(rate * 2)
        buf.putShort(2)
        buf.putShort(16)
        buf.put("data".toByteArray())
        buf.putInt(dataLen)
        for (i in 0 until len) buf.putShort(pcm[i])
        return buf.array()
    }

    // WAV में से (PCM बाइट्स, sample rate) निकालो; WAV न हो तो null
    fun parseWav(bytes: ByteArray): Pair<ByteArray, Int>? {
        if (bytes.size < 44) return null
        if (String(bytes, 0, 4) != "RIFF") return null
        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val rate = bb.getInt(24)
        var pos = 12
        while (pos + 8 <= bytes.size) {
            val id = String(bytes, pos, 4)
            val size = bb.getInt(pos + 4)
            if (id == "data") {
                val start = pos + 8
                val end = if (size < 0 || start + size > bytes.size) bytes.size else start + size
                return Pair(bytes.copyOfRange(start, end), if (rate > 0) rate else 24000)
            }
            if (size < 0) return null
            pos += 8 + size + (size and 1)
        }
        return null
    }

    // एक टुकड़े की आवाज़ का ज़ोर (RMS)
    fun rms(buf: ShortArray, n: Int): Double {
        if (n <= 0) return 0.0
        var sum = 0.0
        for (i in 0 until n) {
            val v = buf[i].toDouble()
            sum += v * v
        }
        return sqrt(sum / n)
    }

    // 0 = एकदम एक जैसी, 1 = बिल्कुल अलग, 2 तक जा सकती है
    fun cosineDistance(a: FloatArray, b: FloatArray): Double {
        val n = min(a.size, b.size)
        if (n == 0) return 2.0
        var dot = 0.0
        var na = 0.0
        var nb = 0.0
        for (i in 0 until n) {
            dot += a[i] * b[i]
            na += a[i] * a[i]
            nb += b[i] * b[i]
        }
        if (na == 0.0 || nb == 0.0) return 2.0
        return 1.0 - dot / (sqrt(na) * sqrt(nb))
    }

    fun mean(list: List<FloatArray>): FloatArray? {
        if (list.isEmpty()) return null
        val n = list[0].size
        val out = FloatArray(n)
        for (v in list) {
            if (v.size != n) continue
            for (i in 0 until n) out[i] += v[i]
        }
        for (i in 0 until n) out[i] /= list.size
        return out
    }

    fun l2(v: FloatArray): FloatArray {
        var s = 0.0
        for (x in v) s += x * x
        val norm = sqrt(s).toFloat()
        if (norm == 0f) return v
        return FloatArray(v.size) { v[it] / norm }
    }
}
