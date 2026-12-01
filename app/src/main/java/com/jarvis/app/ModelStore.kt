package com.jarvis.app

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipFile

// ऐप में जुड़े मॉडल (assets के टुकड़े) जोड़कर फ़ोन में खोलना
//   model_part_NN  -> Vosk हिंदी मॉडल (zip के टुकड़े)
//   spk_part_NN    -> Vosk आवाज़-पहचान मॉडल (zip के टुकड़े)
//   facenet_part_NN-> FaceNet चेहरा मॉडल (.tflite के टुकड़े)
object ModelStore {

    private const val READY = ".ready"

    fun partsOf(ctx: Context, prefix: String): List<String> {
        val all = ctx.assets.list("") ?: return emptyList()
        return all.filter { it.startsWith(prefix) }.sorted()
    }

    // ---- Vosk हिंदी (शब्द पहचान) ----
    fun voskDir(ctx: Context): File? = ensureZipModel(ctx, "model_part_", "vosk-hi")

    // ---- Vosk आवाज़-पहचान ----
    fun spkDir(ctx: Context): File? = ensureZipModel(ctx, "spk_part_", "vosk-spk")

    // ---- FaceNet ----
    fun faceFile(ctx: Context): File? {
        val out = File(ctx.filesDir, "facenet.tflite")
        if (out.exists() && out.length() > 1_000_000L) return out

        val parts = partsOf(ctx, "facenet_part_")
        if (parts.isEmpty()) return null

        return try {
            assemble(ctx, parts, out)
            out
        } catch (e: Exception) {
            out.delete()
            null
        }
    }

    // ---- अंदर के काम ----

    private fun assemble(ctx: Context, parts: List<String>, out: File) {
        FileOutputStream(out).use { os ->
            val buf = ByteArray(256 * 1024)
            for (name in parts) {
                ctx.assets.open(name).use { input ->
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        os.write(buf, 0, n)
                    }
                }
            }
        }
    }

    private fun ensureZipModel(ctx: Context, prefix: String, folder: String): File? {
        val dir = File(ctx.filesDir, folder)
        if (File(dir, READY).exists()) return dir

        val parts = partsOf(ctx, prefix)
        if (parts.isEmpty()) return null

        val zip = File(ctx.cacheDir, "$folder.zip")
        return try {
            dir.deleteRecursively()
            dir.mkdirs()
            assemble(ctx, parts, zip)
            unzip(zip, dir)
            File(dir, READY).writeText("ok")
            dir
        } catch (e: Exception) {
            dir.deleteRecursively()
            null
        } finally {
            zip.delete()
        }
    }

    // zip खोलो; सबसे ऊपर का एक फ़ोल्डर हो तो उसे हटाकर
    private fun unzip(zip: File, dir: File) {
        val root = dir.canonicalPath + File.separator
        ZipFile(zip).use { zf ->
            val entries = zf.entries().toList()
            val names = entries.map { it.name }
            val top = names.firstOrNull()?.substringBefore('/')?.takeIf { t ->
                t.isNotEmpty() && names.all { it.startsWith("$t/") }
            }

            for (e in entries) {
                val rel = if (top != null) e.name.removePrefix("$top/") else e.name
                if (rel.isEmpty()) continue

                val target = File(dir, rel)
                // zip के बाहर लिखने की चाल (zip-slip) रोको
                if (!target.canonicalPath.startsWith(root)) continue

                if (e.isDirectory) {
                    target.mkdirs()
                } else {
                    target.parentFile?.mkdirs()
                    zf.getInputStream(e).use { input ->
                        FileOutputStream(target).use { os -> input.copyTo(os) }
                    }
                }
            }
        }
    }
}
