package com.ares.vrboxstudio

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.*
import android.os.Bundle
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val bg = Color.rgb(9, 11, 19)
    private val panel = Color.rgb(22, 26, 42)
    private val accent = Color.rgb(130, 110, 255)
    private lateinit var root: LinearLayout
    private var cameraExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    private var handLandmarker: HandLandmarker? = null
    private var previewView: PreviewView? = null
    private var overlay: HandOverlay? = null
    private var statusView: TextView? = null
    private var cameraProvider: ProcessCameraProvider? = null
    private var lastTimestamp = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        immersive()
        showHome()
    }

    private fun immersive() {
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
    }

    private fun base(title: String, subtitle: String) {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 16, 24, 16)
            setBackgroundColor(bg)
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.vr_logo)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        header.addView(logo, LinearLayout.LayoutParams(54, 54))
        val titles = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(12,0,0,0) }
        titles.addView(TextView(this).apply {
            text = title; textSize = 25f; setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
        })
        titles.addView(TextView(this).apply {
            text = subtitle; textSize = 12f; setTextColor(Color.LTGRAY)
        })
        header.addView(titles)
        root.addView(header)
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) {
        val b = Button(this).apply {
            text = label; isAllCaps = false; textSize = 14f
            setTextColor(Color.WHITE); setBackgroundColor(panel)
            setOnClickListener { action() }
        }
        root.addView(b, LinearLayout.LayoutParams(-1, 54).apply { setMargins(0, 5, 0, 5) })
    }

    private fun showHome() {
        base("VR BOX STUDIO", "VR móvel • visão computacional")
        val info = TextView(this).apply {
            text = "HAND TRACKING COM MEDIAPIPE"
            textSize = 12f; setTextColor(Color.rgb(110, 225, 180))
            setPadding(0, 12, 0, 8)
        }
        root.addView(info)
        button("🖐  Iniciar hand tracking") { openHandTracking() }
        button("🎮  Biblioteca / experiências") { showGames() }
        button("🕹  Controle Bluetooth") { showController() }
        button("🥽  Visualização VR lado a lado") { showVr() }
        root.addView(TextView(this).apply {
            text = "A câmera precisa ficar desobstruída. No VR Box tradicional, o telefone pode bloquear a câmera frontal."
            setTextColor(Color.LTGRAY); textSize = 11f; setPadding(2, 12, 2, 0)
        })
    }

    private fun page(title: String, desc: String) {
        base(title, desc)
        button("← Voltar ao início") { stopTracking(); showHome() }
    }

    private fun showGames() {
        page("Experiências", "Área inicial para experiências VR móveis")
        root.addView(TextView(this).apply {
            text = "Esta build inclui a interface-base. Jogos externos precisam oferecer suporte a Cardboard/VR móvel; apps de Quest/PCVR não rodam automaticamente no VR Box."
            setTextColor(Color.LTGRAY); textSize = 14f; setPadding(4, 12, 4, 12)
        })
        button("Abrir demonstração VR") { showVr() }
    }

    private fun showController() {
        page("Controle Bluetooth", "Emparelhe o controle pelo Android")
        root.addView(TextView(this).apply {
            text = "1. Abra as configurações Bluetooth.\n2. Emparelhe seu controle VR Box.\n3. Esta versão ainda não mapeia os eixos do joystick para gestos."
            setTextColor(Color.LTGRAY); textSize = 14f; setPadding(4, 12, 4, 12)
        })
        button("Abrir Bluetooth") {
            startActivity(android.content.Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS))
        }
    }

    private fun showVr() {
        page("Modo VR", "Demonstração lado a lado")
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (i in 1..2) row.addView(TextView(this).apply {
            text = "LENTE $i\n\nVR BOX"; gravity = Gravity.CENTER; textSize = 22f
            setTextColor(Color.WHITE); setBackgroundColor(if (i == 1) 0xff202747.toInt() else 0xff30234c.toInt())
        }, LinearLayout.LayoutParams(0, 190, 1f).apply { setMargins(4, 12, 4, 12) })
        root.addView(row)
        root.addView(TextView(this).apply {
            text = "Demonstração 2D dividida. Correção óptica e renderização 3D ainda não implementadas."
            setTextColor(Color.LTGRAY); textSize = 11f
        })
    }

    private fun openHandTracking() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.CAMERA), 71)
            return
        }
        showTrackingScreen()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 71 && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) showTrackingScreen()
        else if (requestCode == 71) Toast.makeText(this, "Permissão da câmera necessária para hand tracking.", Toast.LENGTH_LONG).show()
    }

    private fun showTrackingScreen() {
        stopTracking()
        base("HAND TRACKING", "MediaPipe • até duas mãos")
        val content = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        previewView = PreviewView(this).apply { scaleType = PreviewView.ScaleType.FILL_CENTER }
        overlay = HandOverlay(this)
        content.addView(previewView, FrameLayout.LayoutParams(-1, -1))
        content.addView(overlay, FrameLayout.LayoutParams(-1, -1))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        statusView = TextView(this).apply {
            text = "Iniciando câmera e modelo…"; setTextColor(Color.WHITE); textSize = 12f
        }
        root.addView(statusView)
        button("Parar e voltar") { stopTracking(); showHome() }
        initializeLandmarker()
        startCamera()
    }

    private fun initializeLandmarker() {
        try {
            val baseOptions = BaseOptions.builder().setModelAssetPath("hand_landmarker.task").build()
            val options = HandLandmarker.HandLandmarkerOptions.builder()
                .setBaseOptions(baseOptions)
                .setRunningMode(RunningMode.LIVE_STREAM)
                .setNumHands(2)
                .setMinHandDetectionConfidence(0.5f)
                .setMinHandPresenceConfidence(0.5f)
                .setMinTrackingConfidence(0.5f)
                .setResultListener { result, _ -> runOnUiThread { updateHands(result) } }
                .setErrorListener { error -> runOnUiThread { statusView?.text = "MediaPipe: ${error.message}" } }
                .build()
            handLandmarker = HandLandmarker.createFromOptions(this, options)
        } catch (e: Exception) {
            statusView?.text = "Falha ao carregar modelo: ${e.message}"
        }
    }

    private fun updateHands(result: HandLandmarkerResult) {
        val landmarks = result.landmarks()
        overlay?.setHands(landmarks)
        statusView?.text = if (landmarks.isEmpty()) "Nenhuma mão detectada — ajuste luz e posição da câmera."
            else "${landmarks.size} mão(s) detectada(s) • ${landmarks.sumOf { it.size }} pontos"
    }

    private fun startCamera() {
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener({
            try {
                val provider = future.get()
                cameraProvider = provider
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView?.surfaceProvider)
                }
                val analysis = ImageAnalysis.Builder()
                    .setTargetResolution(android.util.Size(640, 480))
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                    .build()
                analysis.setAnalyzer(cameraExecutor) { image ->
                    try {
                        val bitmap = rgbaToBitmap(image)
                        val rotated = rotateBitmap(bitmap, image.imageInfo.rotationDegrees)
                        val mpImage = BitmapImageBuilder(rotated).build()
                        val now = SystemClock.uptimeMillis().coerceAtLeast(lastTimestamp + 1)
                        lastTimestamp = now
                        handLandmarker?.detectAsync(mpImage, now)
                        if (rotated !== bitmap) rotated.recycle()
                        bitmap.recycle()
                    } catch (_: Exception) { }
                    finally { image.close() }
                }
                provider.unbindAll()
                provider.bindToLifecycle(this as androidx.lifecycle.LifecycleOwner, CameraSelector.DEFAULT_FRONT_CAMERA, preview, analysis)
                statusView?.text = "Câmera ativa • mostre as mãos à lente"
            } catch (e: Exception) {
                statusView?.text = "Não foi possível iniciar câmera frontal: ${e.message}"
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun rgbaToBitmap(image: ImageProxy): Bitmap {
        val plane = image.planes[0]
        val buffer = plane.buffer
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        val bitmap = Bitmap.createBitmap(image.width, image.height, Bitmap.Config.ARGB_8888)
        val rowStride = plane.rowStride
        val pixelStride = plane.pixelStride
        val pixels = IntArray(image.width * image.height)
        for (y in 0 until image.height) for (x in 0 until image.width) {
            val idx = y * rowStride + x * pixelStride
            val r = bytes[idx].toInt() and 0xff
            val g = bytes[idx + 1].toInt() and 0xff
            val b = bytes[idx + 2].toInt() and 0xff
            val a = bytes[idx + 3].toInt() and 0xff
            pixels[y * image.width + x] = (a shl 24) or (r shl 16) or (g shl 8) or b
        }
        bitmap.setPixels(pixels, 0, image.width, 0, 0, image.width, image.height)
        return bitmap
    }

    private fun rotateBitmap(src: Bitmap, degrees: Int): Bitmap {
        if (degrees == 0) return src
        val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
        return Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
    }

    private fun stopTracking() {
        cameraProvider?.unbindAll()
        cameraProvider = null
        handLandmarker?.close()
        handLandmarker = null
        overlay?.setHands(emptyList())
        previewView = null
        overlay = null
    }

    override fun onDestroy() {
        stopTracking()
        cameraExecutor.shutdown()
        super.onDestroy()
    }
}

private class HandOverlay(context: android.content.Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var hands: List<List<com.google.mediapipe.tasks.components.containers.NormalizedLandmark>> = emptyList()
    private val links = arrayOf(
        intArrayOf(0,1,2,3,4), intArrayOf(0,5,6,7,8), intArrayOf(5,9,10,11,12),
        intArrayOf(9,13,14,15,16), intArrayOf(13,17,18,19,20), intArrayOf(0,17)
    )
    fun setHands(value: List<List<com.google.mediapipe.tasks.components.containers.NormalizedLandmark>>) {
        hands = value; invalidate()
    }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        paint.color = Color.rgb(85, 220, 255); paint.strokeWidth = 5f; paint.style = Paint.Style.STROKE
        for (hand in hands) {
            for (chain in links) for (i in 0 until chain.size - 1) {
                val a = hand[chain[i]]; val b = hand[chain[i+1]]
                canvas.drawLine(a.x() * width, a.y() * height, b.x() * width, b.y() * height, paint)
            }
            paint.style = Paint.Style.FILL
            for (point in hand) canvas.drawCircle(point.x() * width, point.y() * height, 5f, paint)
            paint.style = Paint.Style.STROKE
        }
    }
}
