package com.example.myapplication

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.myapplication.inference.OnnxModelRunner
import com.example.myapplication.ui.LiveViewModel
import com.example.myapplication.ui.MainScreen
import com.example.myapplication.ui.MainViewModel
import com.example.myapplication.ui.CaptureMode
import com.example.myapplication.ui.theme.MyApplicationTheme
import com.example.myapplication.signal.CameraPpgExtractor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.asCoroutineDispatcher
import androidx.lifecycle.lifecycleScope

class MainActivity : ComponentActivity() {

    private lateinit var sharedModelRunner: OnnxModelRunner

    private val mainViewModel: MainViewModel by viewModels {
        MainViewModel.Factory(applicationContext, sharedModelRunner)
    }

    private val liveViewModel: LiveViewModel by viewModels {
        LiveViewModel.Factory(
            context = applicationContext,
            modelRunner = sharedModelRunner,
            onStartCamera = { startCamera() }
        )
    }

    private var cameraProvider: androidx.camera.lifecycle.ProcessCameraProvider? = null
    private var cameraControl: androidx.camera.core.CameraControl? = null
    private var cameraInfo: androidx.camera.core.CameraInfo? = null

    private val requestCameraPermission = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted: Boolean ->
        // Permission granted; camera will start when user clicks Start Capture
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sharedModelRunner = OnnxModelRunner(applicationContext)
        val mainExecutor = androidx.core.content.ContextCompat.getMainExecutor(this)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainScreen(mainViewModel = mainViewModel, liveViewModel = liveViewModel)
            }
        }
        requestCameraPermission.launch(Manifest.permission.CAMERA)

        // Stop camera when switching back to DEMO mode
        lifecycleScope.launch {
            mainViewModel.uiState.collect {
                if (it.captureMode != CaptureMode.LIVE) {
                    stopCamera()
                }
            }
        }
    }

    private fun stopCamera() {
        cameraProvider?.unbindAll()
        cameraProvider = null
        cameraControl = null
        cameraInfo = null
        liveViewModel.setCameraControl(cameraControl, cameraInfo)
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            val provider = cameraProviderFuture.get()
            cameraProvider = provider

            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

            val preview = androidx.camera.core.Preview.Builder()
                .build()

            val imageAnalysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                .build()

            imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                val image = imageProxy.image
                if (image != null) {
                    val planes = image.planes
                    if (planes.size >= 1) {
                        val rgbaBuffer = planes[0].buffer
                        val width = image.width
                        val height = image.height
                        val rgba = ByteArray(width * height * 4)
                        rgbaBuffer.rewind()
                        rgbaBuffer.get(rgba, 0, rgba.size)
                        val extractor = CameraPpgExtractor(width, height)
                        val intensity = extractor.extractGreenIntensity(rgba)
                        if (intensity >= 0) {
                            liveScope.launch {
                                liveViewModel.onFrameAnalyzed(intensity, System.nanoTime())
                            }
                        }
                    }
                }
                imageProxy.close()
            }

            val camera = provider.bindToLifecycle(this, cameraSelector, preview, imageAnalysis)
            cameraControl = camera.cameraControl
            cameraInfo = camera.cameraInfo
            liveViewModel.setCameraControl(camera.cameraControl, camera.cameraInfo)
        }, mainExecutor)
    }

    private val cameraExecutor: java.util.concurrent.Executor = java.util.concurrent.Executors.newSingleThreadExecutor()
    private val liveScope = CoroutineScope(Dispatchers.Main)
}
