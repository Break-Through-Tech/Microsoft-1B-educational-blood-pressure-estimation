package com.example.myapplication.ui

import com.example.myapplication.data.DemoWindow
import com.example.myapplication.data.ModelPackage
import com.example.myapplication.data.PredictionResult
import com.example.myapplication.signal.QualityCheckResult

/**
 * Capture mode: demo (pre-recorded windows) or live (camera + flashlight).
 */
enum class CaptureMode {
    DEMO,
    LIVE
}

data class MainUiState(
    val availableModels: List<ModelPackage> = emptyList(),
    val selectedModel: ModelPackage? = null,
    val availableWindows: List<DemoWindow> = emptyList(),
    val selectedWindow: DemoWindow? = null,
    val qualityCheckResult: QualityCheckResult? = null,
    val extractedFeatures: Map<String, Double>? = null,
    val predictionResult: PredictionResult? = null,
    val errorMessage: String? = null,
    // Model loading transparency
    val isModelLoading: Boolean = false,
    val modelLoadStatus: String? = null,
    // Inference timing
    val inferenceDurationMs: Long? = null,
    // Data transparency
    val isSyntheticData: Boolean = false,
    // Capture mode
    val captureMode: CaptureMode = CaptureMode.DEMO
)
