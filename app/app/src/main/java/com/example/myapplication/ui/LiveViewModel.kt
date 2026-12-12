package com.example.myapplication.ui

import android.content.Context
import android.util.Log
import androidx.camera.core.CameraControl
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.CaptureState
import com.example.myapplication.data.LivePpGRepository
import com.example.myapplication.data.PredictionResult as DataPredictionResult
import com.example.myapplication.inference.OnnxModelRunner
import com.example.myapplication.inference.PredictionPipeline
import com.example.myapplication.signal.CameraPpgExtractor
import com.example.myapplication.signal.Group1V1Extractor
import com.example.myapplication.signal.QualityCheckResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "LiveViewModel"

/**
 * ViewModel for the live camera PPG capture screen.
 *
 * Manages:
 * - CameraX lifecycle (Preview + ImageAnalysis use cases)
 * - Torch (flashlight) on/off
 * - Capture state machine: IDLE → COUNTDOWN (3s) → CAPTURING (5s) → COMPLETE
 * - Frame sampling from ImageAnalysis analyzer → LivePpGRepository
 * - Prediction on completed 625-sample window
 */
class LiveViewModel(
    context: Context,
    private val cameraSelector: CameraSelector = CameraSelector.DEFAULT_BACK_CAMERA,
    private val modelRunner: OnnxModelRunner,
    private val sbpModelPath: String = "models/linear_regression_v1/sbp.onnx",
    private val dbpModelPath: String = "models/linear_regression_v1/dbp.onnx",
    private val onStartCamera: () -> Unit = {},
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val mainDispatcher: CoroutineDispatcher = Dispatchers.Main
) : ViewModel() {

    private val _captureState = MutableStateFlow(LivePpGRepositoryCaptureState.IDLE)
    val captureState: StateFlow<LivePpGRepositoryCaptureState> = _captureState.asStateFlow()

    private val _isTorchOn = MutableStateFlow(false)
    val isTorchOn: StateFlow<Boolean> = _isTorchOn.asStateFlow()

    private val _countdownSeconds = MutableStateFlow(0)
    val countdownSeconds: StateFlow<Int> = _countdownSeconds.asStateFlow()

    private val _sampleCount = MutableStateFlow(0)
    val sampleCount: StateFlow<Int> = _sampleCount.asStateFlow()

    private val _predictionResult = MutableStateFlow<UiPredictionResult?>(null)
    val predictionResult: StateFlow<UiPredictionResult?> = _predictionResult.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val liveRepo = LivePpGRepository()
    private val predictionPipeline = PredictionPipeline(modelRunner)
    private var cameraControl: CameraControl? = null
    private var cameraInfo: CameraInfo? = null
    private var captureJob: Job? = null
    private var countdownJob: Job? = null

    val samples: StateFlow<DoubleArray> = liveRepo.samples

    init {
        viewModelScope.launch {
            liveRepo.captureState.collect { state ->
                val uiState = when (state) {
                    CaptureState.IDLE -> LivePpGRepositoryCaptureState.IDLE
                    CaptureState.COUNTDOWN -> LivePpGRepositoryCaptureState.COUNTDOWN
                    CaptureState.CAPTURING -> LivePpGRepositoryCaptureState.CAPTURING
                    CaptureState.COMPLETE -> LivePpGRepositoryCaptureState.COMPLETE
                    else -> LivePpGRepositoryCaptureState.IDLE
                }
                _captureState.update { uiState }
            }
        }
        viewModelScope.launch {
            liveRepo.sampleCount.collect { count ->
                _sampleCount.update { count }
            }
        }
        viewModelScope.launch {
            liveRepo.countdownSeconds.collect { seconds ->
                _countdownSeconds.update { seconds }
            }
        }
    }

    fun toggleTorch() {
        val cameraInfoVal = cameraInfo ?: return
        val hasFlash = cameraInfoVal.hasFlashUnit()
        if (!hasFlash) {
            _errorMessage.update { "No flash unit available on this device" }
            return
        }

        val newState = !_isTorchOn.value
        val control = cameraControl ?: return

        viewModelScope.launch {
            try {
                control.enableTorch(newState)
                _isTorchOn.update { newState }
                _errorMessage.update { null }
            } catch (e: Exception) {
                _errorMessage.update { "Failed to toggle torch: ${e.message}" }
            }
        }
    }

    fun startCapture(sbpModelPath: String? = null, dbpModelPath: String? = null) {
        if (_captureState.value == LivePpGRepositoryCaptureState.CAPTURING ||
            _captureState.value == LivePpGRepositoryCaptureState.COMPLETE
        ) {
            return
        }

        Log.d(TAG, "startCapture: beginning capture sequence")
        _predictionResult.update { null }
        _errorMessage.update { null }
        captureJob?.cancel()
        countdownJob?.cancel()

        // Use provided model paths, or fall back to instance defaults
        val effectiveSbpPath = sbpModelPath ?: this.sbpModelPath
        val effectiveDbpPath = dbpModelPath ?: this.dbpModelPath

        // Load ONNX models before starting capture
        Log.d(TAG, "startCapture: loading ONNX models: $effectiveSbpPath / $effectiveDbpPath")
        val loadSuccess = modelRunner.loadModelsFromAssets(effectiveSbpPath, effectiveDbpPath)
        if (!loadSuccess) {
            val errorMsg = modelRunner.loadError ?: "unknown error"
            Log.e(TAG, "startCapture: ONNX model load failed - $errorMsg")
            _errorMessage.update { "Failed to load ONNX models: $errorMsg" }
            return
        }
        Log.d(TAG, "startCapture: ONNX models loaded successfully")

        // Start camera if not already running
        Log.d(TAG, "startCapture: starting camera")
        onStartCamera()

        // Wait for camera to be ready (cameraInfo/cameraControl set by listener callback)
        viewModelScope.launch {
            val maxWaitMs = 3000L
            val startTime = System.currentTimeMillis()
            while (cameraControl == null || cameraInfo == null) {
                if (System.currentTimeMillis() - startTime > maxWaitMs) {
                    Log.e(TAG, "startCapture: camera not ready within timeout")
                    _errorMessage.update { "Camera not ready" }
                    return@launch
                }
                delay(50L)
            }

            val cameraInfoVal = cameraInfo!!
            if (!cameraInfoVal.hasFlashUnit()) {
                Log.e(TAG, "startCapture: no flash unit")
                _errorMessage.update { "No flash unit available on this device" }
                return@launch
            }
            val control = cameraControl!!
            try {
                control.enableTorch(true)
                _isTorchOn.update { true }
                _errorMessage.update { null }
                Log.d(TAG, "startCapture: torch enabled")
            } catch (e: Exception) {
                Log.e(TAG, "startCapture: failed to enable torch", e)
                _errorMessage.update { "Failed to enable torch: ${e.message}" }
                return@launch
            }

            liveRepo.startCountdown()
            Log.d(TAG, "startCapture: countdown started")

            countdownJob = viewModelScope.launch {
                for (i in 3 downTo 1) {
                    _countdownSeconds.update { i }
                    delay(1000L)
                }
                if (_captureState.value == LivePpGRepositoryCaptureState.COUNTDOWN) {
                    liveRepo.skipCountdown()
                    captureStartTime()
                }
            }
        }
    }

    fun skipCountdown() {
        countdownJob?.cancel()
        liveRepo.skipCountdown()
        captureStartTime()
    }

    private fun captureStartTime() {
        captureJob = viewModelScope.launch {
            while (_captureState.value != LivePpGRepositoryCaptureState.COMPLETE) {
                delay(100L)
                if (_captureState.value == LivePpGRepositoryCaptureState.IDLE) {
                    return@launch
                }
            }
            // Turn off torch as soon as capture is complete to minimize on-time
            toggleTorchOff()
            runPrediction()
        }
    }

    private fun runPrediction() {
        Log.d(TAG, "runPrediction: starting prediction")
        val window = liveRepo.getCompletedWindow() ?: run {
            Log.e(TAG, "runPrediction: no completed window available")
            _predictionResult.update { UiPredictionResult(QualityCheckResult.BAD_INPUT, null, null, "No window data") }
            toggleTorchOff()
            return
        }
        Log.d(TAG, "runPrediction: window obtained, size=${window.size}")

        // Log signal statistics
        val mean = window.average()
        val std = Math.sqrt(window.map { (it - mean) * it }.sum() / window.size)
        val min = window.minOrNull() ?: 0.0
        val max = window.maxOrNull() ?: 0.0
        Log.d(TAG, "runPrediction: signal stats mean=$mean std=$std min=$min max=$max")

        viewModelScope.launch(ioDispatcher) {
            try {
                Log.d(TAG, "runPrediction: calling pipeline.execute")
                val result: DataPredictionResult = predictionPipeline.execute(window)
                Log.d(TAG, "runPrediction: pipeline.execute completed, status=${result.status}, sbp=${result.sbp}, dbp=${result.dbp}")
                withContext(mainDispatcher) {
                    _predictionResult.update {
                        UiPredictionResult(
                            status = result.status,
                            sbp = result.sbp,
                            dbp = result.dbp,
                            errorMessage = result.errorMessage
                        )
                    }
                    if (result.status == QualityCheckResult.PASS) {
                        _errorMessage.update { null }
                    } else {
                        _errorMessage.update { "Signal rejected: ${result.status}" }
                    }
                    toggleTorchOff()
                }
            } catch (e: Exception) {
                Log.e(TAG, "runPrediction: pipeline.execute threw exception", e)
                withContext(mainDispatcher) {
                    _errorMessage.update { "Prediction failed: ${e.message}" }
                    toggleTorchOff()
                }
            }
        }
    }

    private fun toggleTorchOff() {
        val control = cameraControl ?: return
        viewModelScope.launch {
            try {
                control.enableTorch(false)
                _isTorchOn.update { false }
            } catch (e: Exception) {
                // ignore
            }
        }
    }

    fun cancelCapture() {
        captureJob?.cancel()
        countdownJob?.cancel()
        liveRepo.cancelCapture()
        toggleTorchOff()
    }

    /**
     * Called by the ImageAnalysis analyzer on each frame.
     * Marshals to main dispatcher and feeds sample to LivePpGRepository.
     */
    suspend fun onFrameAnalyzed(intensity: Double, timestampNs: Long) {
        withContext(mainDispatcher) {
            liveRepo.addSample(intensity, timestampNs)
        }
    }

    /**
     * Set the CameraControl and CameraInfo after CameraX binds successfully.
     * Called from MainActivity.
     */
    fun setCameraControl(control: CameraControl?, info: CameraInfo?) {
        cameraControl = control
        cameraInfo = info
    }

    override fun onCleared() {
        captureJob?.cancel()
        countdownJob?.cancel()
        toggleTorchOff()
        modelRunner.close()
        super.onCleared()
    }

    class Factory(
        private val context: Context,
        private val cameraSelector: CameraSelector = CameraSelector.DEFAULT_BACK_CAMERA,
        private val modelRunner: OnnxModelRunner,
        private val sbpModelPath: String = "models/linear_regression_v1/sbp.onnx",
        private val dbpModelPath: String = "models/linear_regression_v1/dbp.onnx",
        private val onStartCamera: () -> Unit = {}
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LiveViewModel(
                context = context,
                cameraSelector = cameraSelector,
                modelRunner = modelRunner,
                sbpModelPath = sbpModelPath,
                dbpModelPath = dbpModelPath,
                onStartCamera = onStartCamera
            ) as T
        }
    }
}

/**
 * Capture state enum used by LiveViewModel (mirrors LivePpGRepository.CaptureState
 * but kept separate for UI consumption).
 */
enum class LivePpGRepositoryCaptureState {
    IDLE,
    COUNTDOWN,
    CAPTURING,
    COMPLETE
}

/**
 * UI-friendly prediction result wrapper for LiveViewModel.
 */
data class UiPredictionResult(
    val status: QualityCheckResult,
    val sbp: Double? = null,
    val dbp: Double? = null,
    val errorMessage: String? = null
)
