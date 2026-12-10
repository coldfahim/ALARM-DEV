package com.fajr.alarm

import android.Manifest
import android.app.KeyguardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.SystemClock
import android.view.Gravity
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import kotlin.math.abs

class AlarmActivity : AppCompatActivity() {
    private lateinit var pv: PreviewView
    private lateinit var head: TextView
    private lateinit var dots: TextView
    private var step = 0
    private var since = 0L
    private var blink = 0
    private var done = false
    private val steps = listOf(
        "মুখ গোল বৃত্তের ভেতরে রাখুন", "মাথা ডান দিকে ঘোরান",
        "মাথা বাম দিকে ঘোরান", "মৃদু হাসুন", "চোখে পলক দিন"
    )
    private val det by lazy {
        FaceDetection.getClient(
            FaceDetectorOptions.Builder().setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL).build()
        )
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        setShowWhenLocked(true); setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        getSystemService(KeyguardManager::class.java).requestDismissKeyguard(this, null)
        val p = Cfg.p(this)
        val light = p.getBoolean("ringlight", false)
        if (p.getBoolean("bright", true)) window.attributes = window.attributes.also { it.screenBrightness = 1f }
        val tc = if (light) Ui.BG else Ui.CREAM
        pv = PreviewView(this)
        head = Ui.text(this, "", 20f, tc, true).apply { setPadding(32, 64, 32, 16) }
        dots = Ui.text(this, "", 30f, if (light) Ui.BG else Ui.GOLD).apply { setPadding(32, 16, 32, 64) }
        setContentView(FrameLayout(this).apply {
            addView(pv); addView(CircleOverlay(this@AlarmActivity, light))
            addView(head, FrameLayout.LayoutParams(-1, -2, Gravity.TOP))
            addView(dots, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM))
        })
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {}
        })
        update()
        if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) start()
        else requestPermissions(arrayOf(Manifest.permission.CAMERA), 1)
    }

    override fun onRequestPermissionsResult(rc: Int, p: Array<out String>, r: IntArray) {
        super.onRequestPermissionsResult(rc, p, r)
        if (r.firstOrNull() == PackageManager.PERMISSION_GRANTED) start()
        else head.text = "ক্যামেরার অনুমতি দিন, নাহলে অ্যালার্ম বন্ধ হবে না।"
    }

    private fun update(msg: String? = null) {
        head.text = "ফজরের সময় হয়েছে! অযু করে মুখ দেখান\n\nধাপ ${step + 1}/5: ${msg ?: steps[step]}"
        dots.text = (0..4).joinToString(" ") { if (it < step) "●" else "○" }
    }

    private fun start() {
        val f = ProcessCameraProvider.getInstance(this)
        f.addListener({
            val prev = Preview.Builder().build().also { it.setSurfaceProvider(pv.surfaceProvider) }
            val an = ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
            an.setAnalyzer(ContextCompat.getMainExecutor(this), ::analyze)
            f.get().unbindAll()
            f.get().bindToLifecycle(this, CameraSelector.DEFAULT_FRONT_CAMERA, prev, an)
        }, ContextCompat.getMainExecutor(this))
    }

    @androidx.annotation.OptIn(ExperimentalGetImage::class)
    private fun analyze(px: ImageProxy) {
        val im = px.image
        if (im == null || done) { px.close(); return }
        val rot = px.imageInfo.rotationDegrees
        val iw = if (rot % 180 == 0) px.width else px.height
        val ih = if (rot % 180 == 0) px.height else px.width
        det.process(InputImage.fromMediaImage(im, rot))
            .addOnSuccessListener { fs -> onFaces(fs, iw, ih) }
            .addOnCompleteListener { px.close() }
    }

    private fun onFaces(fs: List<Face>, iw: Int, ih: Int) {
        if (done) return
        val f = fs.maxByOrNull { it.boundingBox.width() }
        if (f == null) { since = 0; update("মুখ দেখা যাচ্ছে না, ক্যামেরার সামনে আসুন"); return }
        val bb = f.boundingBox
        val inCircle = abs(bb.exactCenterX() / iw - 0.5f) < 0.15f && abs(bb.exactCenterY() / ih - 0.5f) < 0.15f &&
            bb.width().toFloat() / iw in 0.25f..0.8f
        val y = f.headEulerAngleY * (if (Cfg.p(this).getBoolean("swap", false)) -1 else 1)
        val le = f.leftEyeOpenProbability ?: -1f
        val re = f.rightEyeOpenProbability ?: -1f
        val now = SystemClock.elapsedRealtime()
        var ok = false
        when (step) {
            0 -> if (inCircle) { if (since == 0L) since = now; ok = now - since >= 1000 } else { since = 0; update("মুখ বৃত্তের মাঝখানে আনুন") }
            1 -> ok = y < -20
            2 -> ok = y > 20
            3 -> ok = (f.smilingProbability ?: 0f) > 0.7f
            4 -> {
                val open = le > 0.7f && re > 0.7f
                val shut = le in 0f..0.3f && re in 0f..0.3f
                if (blink == 0 && open) blink = 1 else if (blink == 1 && shut) blink = 2 else if (blink == 2 && open) ok = true
            }
        }
        if (ok) { step++; since = 0; if (step >= 5) finishAlarm() else update() }
    }

    private fun finishAlarm() {
        if (done) return
        done = true
        startService(Intent(this, AlarmService::class.java).setAction("STOP"))
        finish()
    }
}
