package com.jarvis.app

import android.Manifest
import android.app.Activity
import android.content.ContentValues
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.hardware.Camera
import android.media.ExifInterface
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.view.Gravity
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

// कैमरा: स्क्रीन पर लाइव दिखता है, फोटो चुपके से कभी नहीं खिंचती।
// mode: photo (फोटो), enroll (मेरा चेहरा सीखो), verify (मुझे पहचानो), scene (मैं कहाँ बैठा हूँ)
@Suppress("DEPRECATION")
class CameraActivity : Activity(), SurfaceHolder.Callback {

    private companion object {
        const val REQ_CAMERA = 31
    }

    private val ui = Handler(Looper.getMainLooper())
    private lateinit var surface: SurfaceView
    private lateinit var info: TextView
    private lateinit var snapBtn: Button

    private var camera: Camera? = null
    private var camId = 0
    private var mode = "photo"
    private var surfaceReady = false
    private var previewOn = false
    private var busy = false
    private var cancelled = false
    private var countdownToken = 0

    private var face: FaceEngine? = null
    @Volatile private var faceError: String? = null
    @Volatile private var faceLoaded = false

    private val enrollVecs = ArrayList<FloatArray>()
    private var enrollFails = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppSettings.init(this)
        mode = intent.getStringExtra("mode") ?: "photo"
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        buildUi()

        // चेहरे वाले काम के लिए मॉडल पीछे से तैयार करो
        if (mode == "enroll" || mode == "verify") {
            val fe = FaceEngine(this)
            face = fe
            Thread {
                faceError = fe.load()
                faceLoaded = true
            }.start()
        }

        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.CAMERA), REQ_CAMERA)
        }
    }

    // फ़ोटो और चेहरे के लिए सामने का कैमरा; "कहाँ बैठा हूँ" के लिए पीछे का
    private fun wantFront(): Boolean = mode != "scene"

    private fun buildUi() {
        val root = FrameLayout(this)
        root.setBackgroundColor(Color.BLACK)

        surface = SurfaceView(this)
        surface.holder.addCallback(this)
        root.addView(
            surface,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
                Gravity.CENTER
            )
        )

        info = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 18f
            gravity = Gravity.CENTER
            setBackgroundColor(0x99000000.toInt())
            setPadding(24, 24, 24, 24)
            text = "कैमरा खुल रहा है..."
        }
        root.addView(
            info,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP
            )
        )

        snapBtn = Button(this).apply {
            text = "अभी खींचो"
            setOnClickListener {
                countdownToken++
                capture()
            }
            visibility = if (mode == "photo") View.VISIBLE else View.GONE
        }
        val flipBtn = Button(this).apply {
            text = "कैमरा पलटो"
            setOnClickListener { flip() }
        }
        val closeBtn = Button(this).apply {
            text = "बंद करो"
            setOnClickListener {
                cancelled = true
                finish()
            }
        }

        val bar = LinearLayout(this)
        bar.orientation = LinearLayout.HORIZONTAL
        bar.setBackgroundColor(0x99000000.toInt())
        bar.setPadding(16, 16, 16, 16)
        val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        bar.addView(snapBtn, lp)
        bar.addView(flipBtn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        bar.addView(closeBtn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(
            bar,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM
            )
        )

        setContentView(root)
    }

    // ---- कैमरा चालू करना ----

    override fun surfaceCreated(holder: SurfaceHolder) {
        surfaceReady = true
        openCameraIfAllowed()
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {}

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        surfaceReady = false
        releaseCamera()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_CAMERA) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openCameraIfAllowed()
            } else {
                finishWith("कैमरे की अनुमति नहीं मिली")
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (surfaceReady) openCameraIfAllowed()
    }

    override fun onPause() {
        super.onPause()
        countdownToken++
        releaseCamera()
    }

    private fun openCameraIfAllowed() {
        if (camera != null) return
        if (!surfaceReady) return
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) return

        val id = findCamera(wantFront())
        if (id < 0) {
            finishWith("इस फ़ोन में कैमरा नहीं मिला")
            return
        }
        camId = id

        try {
            val cam = Camera.open(id)
            camera = cam
            setup(cam, id)
            cam.setPreviewDisplay(surface.holder)
            cam.startPreview()
            previewOn = true
            busy = false
            startFlow()
        } catch (e: Exception) {
            releaseCamera()
            finishWith("कैमरा खुल नहीं पाया")
        }
    }

    private fun findCamera(front: Boolean): Int {
        val n = Camera.getNumberOfCameras()
        val want = if (front) Camera.CameraInfo.CAMERA_FACING_FRONT else Camera.CameraInfo.CAMERA_FACING_BACK
        for (i in 0 until n) {
            val ci = Camera.CameraInfo()
            Camera.getCameraInfo(i, ci)
            if (ci.facing == want) return i
        }
        return if (n > 0) 0 else -1
    }

    private fun setup(cam: Camera, id: Int) {
        val ci = Camera.CameraInfo()
        Camera.getCameraInfo(id, ci)
        val front = ci.facing == Camera.CameraInfo.CAMERA_FACING_FRONT

        // स्क्रीन सीधी (portrait) मानी गई है
        val display = if (front) (360 - ci.orientation % 360) % 360 else (ci.orientation + 360) % 360
        cam.setDisplayOrientation(display)

        val p = cam.parameters
        val previews = p.supportedPreviewSizes
        val ratioOk = previews.filter { abs(it.width.toFloat() / it.height - 4f / 3f) < 0.05f }
        val pv = (if (ratioOk.isNotEmpty()) ratioOk else previews)
            .minByOrNull { abs(it.width * it.height - 1_000_000) }
        if (pv != null) p.setPreviewSize(pv.width, pv.height)

        if (pv != null) {
            val pics = p.supportedPictureSizes
            val same = pics.filter { abs(it.width.toFloat() / it.height - pv.width.toFloat() / pv.height) < 0.05f }
            val pic = (if (same.isNotEmpty()) same else pics)
                .minByOrNull { abs(it.width * it.height - 2_000_000) }
            if (pic != null) p.setPictureSize(pic.width, pic.height)
        }

        if (p.supportedFocusModes?.contains(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE) == true) {
            p.focusMode = Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE
        }
        p.jpegQuality = 85
        p.setRotation(ci.orientation)
        try {
            cam.parameters = p
        } catch (e: Exception) {
        }

        // पूरी चौड़ाई, सही अनुपात (portrait में चौड़ाई-ऊँचाई उलटी हो जाती हैं)
        if (pv != null) {
            val screenW = resources.displayMetrics.widthPixels
            val h = (screenW * pv.width.toFloat() / pv.height).toInt()
            val lp = surface.layoutParams as FrameLayout.LayoutParams
            lp.width = screenW
            lp.height = h
            lp.gravity = Gravity.CENTER
            surface.layoutParams = lp
        }
    }

    private fun flip() {
        countdownToken++
        releaseCamera()
        // दूसरी तरफ़ का कैमरा: बारी-बारी
        val n = Camera.getNumberOfCameras()
        if (n < 2) {
            info.text = "इस फ़ोन में एक ही कैमरा है"
            openCameraIfAllowed()
            return
        }
        flipFront = !flipFront
        openCameraIfAllowedWith(flipFront)
    }

    private var flipFront = false

    private fun openCameraIfAllowedWith(front: Boolean) {
        val id = findCamera(front)
        if (id < 0) return
        try {
            val cam = Camera.open(id)
            camera = cam
            camId = id
            setup(cam, id)
            cam.setPreviewDisplay(surface.holder)
            cam.startPreview()
            previewOn = true
            busy = false
            startFlow()
        } catch (e: Exception) {
            releaseCamera()
            finishWith("कैमरा खुल नहीं पाया")
        }
    }

    private fun releaseCamera() {
        try {
            camera?.stopPreview()
        } catch (e: Exception) {
        }
        try {
            camera?.release()
        } catch (e: Exception) {
        }
        camera = null
        previewOn = false
    }

    // ---- कैमरा चालू होने के बाद का क्रम ----

    private fun startFlow() {
        when (mode) {
            "photo" -> countdown(3, "फोटो खिंचने वाली है")
            "enroll" -> countdown(3, "सीधे कैमरे में देखिए, तीन फोटो लूँगा")
            "verify" -> countdown(2, "सीधे कैमरे में देखिए")
            "scene" -> countdown(
                3,
                "यह फोटो Google Gemini को भेजी जाएगी। कैमरा सामने की जगह की तरफ़ रखिए"
            )
        }
    }

    private fun countdown(from: Int, text: String) {
        val token = ++countdownToken
        info.text = text
        tick(token, from)
    }

    private fun tick(token: Int, left: Int) {
        if (token != countdownToken || isFinishing) return
        if (left <= 0) {
            capture()
            return
        }
        info.text = info.text.toString().substringBefore("  ·") + "  ·  $left"
        ui.postDelayed({ tick(token, left - 1) }, 1000)
    }

    private fun capture() {
        val cam = camera ?: return
        if (busy || !previewOn) return

        // चेहरे का मॉडल तैयार होने तक रुको
        if ((mode == "enroll" || mode == "verify") && !faceLoaded) {
            info.text = "चेहरे का मॉडल तैयार हो रहा है..."
            ui.postDelayed({ capture() }, 700)
            return
        }
        val fe = faceError
        if ((mode == "enroll" || mode == "verify") && fe != null) {
            finishWith(fe)
            return
        }

        busy = true
        try {
            cam.takePicture(null, null, Camera.PictureCallback { data, _ ->
                previewOn = false
                Thread { onJpeg(data) }.start()
            })
        } catch (e: Exception) {
            busy = false
            finishWith("फोटो नहीं ली जा सकी")
        }
    }

    // ---- फोटो मिलने के बाद ----

    private fun onJpeg(data: ByteArray) {
        try {
            when (mode) {
                "photo" -> {
                    val where = savePhoto(data)
                    finishWith(if (where != null) "फोटो खींच ली, $where है" else "फोटो सेव नहीं हो पाई")
                }
                "enroll" -> onEnroll(data)
                "verify" -> onVerify(data)
                "scene" -> onScene(data)
                else -> finishWith("यह काम समझ नहीं आया")
            }
        } catch (e: Throwable) {
            finishWith("गड़बड़ हुई: " + (e.message ?: ""))
        }
    }

    private fun onEnroll(data: ByteArray) {
        val bmp = decodeOriented(data, 1280)
        val v = if (bmp != null) face?.embed(bmp) else null

        if (v != null) enrollVecs.add(v) else enrollFails++
        runOnUiThread {
            info.text = "ली गई: ${enrollVecs.size} / 3"
        }

        if (enrollVecs.size >= 3) {
            val avg = AudioUtil.mean(enrollVecs)
            if (avg != null) {
                AppSettings.ownerFace = AudioUtil.l2(avg)
                finishWith("आपका चेहरा याद कर लिया")
            } else {
                finishWith("चेहरा याद नहीं हो पाया")
            }
            return
        }
        if (enrollFails >= 4) {
            finishWith("चेहरा साफ़ नहीं दिखा, रोशनी में फिर कोशिश कीजिए")
            return
        }

        // अगला फोटो: कैमरा फिर चालू करके, थोड़ी देर बाद
        ui.post {
            try {
                camera?.startPreview()
                previewOn = true
                busy = false
                countdown(1, "थोड़ा सिर हिलाइए, फिर सीधे देखिए")
            } catch (e: Exception) {
                finishWith("कैमरा दोबारा चालू नहीं हुआ")
            }
        }
    }

    private fun onVerify(data: ByteArray) {
        val owner = AppSettings.ownerFace
        if (owner == null) {
            finishWith("पहले अपना चेहरा सिखाइए")
            return
        }
        val bmp = decodeOriented(data, 1280)
        val v = if (bmp != null) face?.embed(bmp) else null
        if (v == null) {
            finishWith("चेहरा नहीं दिखा")
            return
        }
        val sim = 1.0 - AudioUtil.cosineDistance(owner, v)
        JarvisBus.log("चेहरा मिलान: %.2f".format(Locale.US, sim))
        if (sim * 100 >= AppSettings.faceThreshold) {
            finishWith("हाँ, आप ही मालिक हैं")
        } else {
            finishWith("मैं पहचान नहीं पाया")
        }
    }

    private fun onScene(data: ByteArray) {
        val key = AppSettings.geminiKey
        if (key.isBlank() || !AppSettings.sceneConsent) {
            finishWith("Gemini की चाबी या मंज़ूरी नहीं है, फोटो नहीं भेजी")
            return
        }
        runOnUiThread { info.text = "Gemini को फोटो भेजी, जवाब का इंतज़ार..." }

        val small = decodeOriented(data, 1024)
        if (small == null) {
            finishWith("फोटो खुल नहीं पाई")
            return
        }
        val out = ByteArrayOutputStream()
        small.compress(Bitmap.CompressFormat.JPEG, 80, out)

        val q = "इस तस्वीर में जो जगह या माहौल दिख रहा है, उसे दो-तीन छोटे हिंदी वाक्यों में बताओ। " +
            "किसी इंसान की पहचान या नाम मत बताओ।"
        val r = GeminiClient.describe(key, out.toByteArray(), q)
        if (r.text != null) {
            finishWith(r.text.take(400), false)
        } else {
            JarvisBus.lastError = r.error ?: ""
            finishWith("Gemini से जवाब नहीं मिला")
        }
    }

    // ---- सहायक ----

    // JPEG खोलकर सीधा करो (EXIF के हिसाब से)
    private fun decodeOriented(data: ByteArray, maxSide: Int): Bitmap? {
        val bounds = BitmapFactory.Options()
        bounds.inJustDecodeBounds = true
        BitmapFactory.decodeByteArray(data, 0, data.size, bounds)
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > maxSide) sample *= 2

        val opts = BitmapFactory.Options()
        opts.inSampleSize = sample
        val bmp = BitmapFactory.decodeByteArray(data, 0, data.size, opts) ?: return null

        val rot = try {
            val exif = ExifInterface(ByteArrayInputStream(data))
            when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        } catch (e: Exception) {
            0
        }
        if (rot == 0) return bmp

        val m = Matrix()
        m.postRotate(rot.toFloat())
        return Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
    }

    private fun savePhoto(data: ByteArray): String? {
        val name = "jarvis_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".jpg"
        return try {
            if (Build.VERSION.SDK_INT >= 29) {
                val cv = ContentValues()
                cv.put(MediaStore.Images.Media.DISPLAY_NAME, name)
                cv.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                cv.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Jarvis")
                val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv)
                    ?: return null
                contentResolver.openOutputStream(uri)?.use { it.write(data) }
                "गैलरी के Jarvis फ़ोल्डर में"
            } else {
                val dir = getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                File(dir, name).writeBytes(data)
                "ऐप के फोटो फ़ोल्डर में"
            }
        } catch (e: Exception) {
            null
        }
    }

    // नतीजा बोलो और बंद हो जाओ
    private fun finishWith(text: String, quick: Boolean = true) {
        if (cancelled) return
        cancelled = true
        runOnUiThread {
            info.text = text
            val svc = JarvisService.instance
            if (svc != null) {
                svc.say(text, quick)
            } else {
                Toast.makeText(this, text, Toast.LENGTH_LONG).show()
            }
            ui.postDelayed({ if (!isFinishing) finish() }, 1500)
        }
    }

    override fun onDestroy() {
        countdownToken++
        releaseCamera()
        face?.close()
        super.onDestroy()
    }
}
