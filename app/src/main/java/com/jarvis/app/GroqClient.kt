package com.jarvis.app

import org.json.JSONObject
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL

// Groq Whisper: बोली हुई आवाज़ (WAV) को लिखे हुए शब्दों में बदलता है (इंटरनेट चाहिए)
object GroqClient {

    class Result(val text: String?, val error: String?)

    private const val ENDPOINT = "https://api.groq.com/openai/v1/audio/transcriptions"
    private const val MODEL = "whisper-large-v3"

    // Whisper को शब्दों का अंदाज़ा देने वाली छोटी पंक्ति (ताकि कमांड के शब्द सही लिखे)
    private const val HINT =
        "जार्विस। पहला नंबर को बुलाओ। दूसरा नंबर को बुलाओ। पाँचवा नंबर को बुलाओ। सब को बुलाओ। " +
            "ज़ोया, लिया, स्टोन, माया को बुलाओ। एंड्रॉयड ऐप बनाओ। वेबसाइट बनाओ। " +
            "यूट्यूब खोलो। इंस्टाग्राम खोलो। गाना चलाओ। पैकेज इंस्टॉल करो। फोटो खींचो। याद रखो। समय बताओ।"

    fun transcribe(key: String, wav: ByteArray): Result {
        if (key.isBlank()) return Result(null, "Groq की चाबी खाली है")

        val boundary = "----jarvis" + System.nanoTime()
        var conn: HttpURLConnection? = null
        return try {
            conn = URL(ENDPOINT).openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.doOutput = true
            conn.connectTimeout = 4000
            conn.readTimeout = 9000
            conn.setRequestProperty("Authorization", "Bearer $key")
            conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")

            conn.outputStream.use { out ->
                writeField(out, boundary, "model", MODEL)
                writeField(out, boundary, "language", "hi")
                writeField(out, boundary, "temperature", "0")
                writeField(out, boundary, "prompt", HINT)
                writeFile(out, boundary, "file", "speech.wav", "audio/wav", wav)
                out.write("--$boundary--\r\n".toByteArray())
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() } ?: ""

            if (code in 200..299) {
                Result(JSONObject(body).optString("text", "").trim(), null)
            } else {
                Result(null, "Groq HTTP $code: " + shortError(body))
            }
        } catch (e: Exception) {
            Result(null, "Groq से जुड़ नहीं पाया: " + (e.message ?: e.javaClass.simpleName))
        } finally {
            conn?.disconnect()
        }
    }

    private fun shortError(body: String): String {
        return try {
            JSONObject(body).getJSONObject("error").optString("message", body).take(160)
        } catch (e: Exception) {
            body.take(160)
        }
    }

    private fun writeField(out: OutputStream, boundary: String, name: String, value: String) {
        val head = "--$boundary\r\nContent-Disposition: form-data; name=\"$name\"\r\n\r\n"
        out.write(head.toByteArray(Charsets.UTF_8))
        out.write(value.toByteArray(Charsets.UTF_8))
        out.write("\r\n".toByteArray())
    }

    private fun writeFile(
        out: OutputStream,
        boundary: String,
        name: String,
        fileName: String,
        type: String,
        data: ByteArray
    ) {
        val head = "--$boundary\r\nContent-Disposition: form-data; name=\"$name\"; " +
            "filename=\"$fileName\"\r\nContent-Type: $type\r\n\r\n"
        out.write(head.toByteArray(Charsets.UTF_8))
        out.write(data)
        out.write("\r\n".toByteArray())
    }
}
