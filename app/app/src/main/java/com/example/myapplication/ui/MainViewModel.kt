package com.example.myapplication.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.DemoRepository
import com.example.myapplication.data.DemoWindow
import com.example.myapplication.data.ModelPackage
import com.example.myapplication.data.ModelRepository
import com.example.myapplication.data.PredictionResult
import com.example.myapplication.inference.OnnxModelRunner
import com.example.myapplication.inference.PredictionPipeline
import com.example.myapplication.signal.Group1V1Extractor
import com.example.myapplication.signal.QualityCheckResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.TimeSource.Monotonic
import kotlin.time.measureTime

class MainViewModel(
    context: Context? = null,
    private val modelRepository: ModelRepository = ModelRepository(context),
    private val demoRepository: DemoRepository = DemoRepository(context),
    private val modelRunner: OnnxModelRunner = OnnxModelRunner(context),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val mainDispatcher: CoroutineDispatcher = Dispatchers.Main
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch(ioDispatcher) {
            val models = modelRepository.loadModelPackages()
            val windows = demoRepository.loadDemoWindows()

            val initialModel = models.firstOrNull()
            val initialWindow = windows.firstOrNull()

            if (initialModel != null) {
                loadModelsWithStatus(initialModel)
            } else {
                withContext(mainDispatcher) {
                    _uiState.update {
                        it.copy(
                            availableModels = models,
                            availableWindows = windows,
                            selectedWindow = initialWindow,
                            modelLoadStatus = "No models found in assets/models/",
                            isSyntheticData = initialWindow?.isSynthetic ?: false
                        )
                    }
                }
            }

            withContext(mainDispatcher) {
                _uiState.update {
                    it.copy(
                        availableModels = models,
                        availableWindows = windows,
                        selectedModel = initialModel,
                        selectedWindow = initialWindow,
                        isSyntheticData = initialWindow?.isSynthetic ?: false
                    )
                }
            }

            if (initialWindow != null) {
                runPredictionInternal(initialWindow)
            }
        }
    }

    private suspend fun loadModelsWithStatus(model: ModelPackage) {
        withContext(mainDispatcher) {
            _uiState.update {
                it.copy(
                    isModelLoading = true,
                    modelLoadStatus = "Loading ${model.metadata.displayName} ONNX weights from assets..."
                )
            }
        }

        val success = modelRunner.loadModelsFromAssets(model.sbpModelPath, model.dbpModelPath)
        modelRunner.metadata = model.metadata

        withContext(mainDispatcher) {
            _uiState.update {
                it.copy(
                    isModelLoading = false,
                    modelLoadStatus = if (success) {
                        "${model.metadata.displayName} loaded (SBP + DBP ONNX sessions ready)"
                    } else {
                        "Failed to load ${model.metadata.displayName}: ${modelRunner.loadError ?: "unknown error"}"
                    }
                )
            }
        }
    }

    fun selectModel(modelId: String) {
        val model = _uiState.value.availableModels.find { it.id == modelId } ?: return
        viewModelScope.launch(ioDispatcher) {
            loadModelsWithStatus(model)

            withContext(mainDispatcher) {
                _uiState.update { it.copy(selectedModel = model) }
            }

            val currentWindow = _uiState.value.selectedWindow
            if (currentWindow != null) {
                runPredictionInternal(currentWindow)
            }
        }
    }

    fun selectDemoWindow(windowId: String) {
        val window = _uiState.value.availableWindows.find { it.id == windowId } ?: return

        viewModelScope.launch(ioDispatcher) {
            withContext(mainDispatcher) {
                _uiState.update {
                    it.copy(
                        selectedWindow = window,
                        isSyntheticData = window.isSynthetic
                    )
                }
            }
            runPredictionInternal(window)
        }
    }

    fun selectRandomWindow() {
        val windows = _uiState.value.availableWindows
        if (windows.isEmpty()) return
        val randomWindow = windows.random()
        selectDemoWindow(randomWindow.id)
    }

    fun selectCaptureMode(mode: CaptureMode) {
        viewModelScope.launch(mainDispatcher) {
            _uiState.update {
                it.copy(captureMode = mode)
            }
        }
    }

    fun predictNow() {
        val window = _uiState.value.selectedWindow ?: return
        viewModelScope.launch(ioDispatcher) {
            runPredictionInternal(window)
        }
    }

    private suspend fun runPredictionInternal(window: DemoWindow) {
        val timing = Monotonic.markNow()
        val result = withContext(ioDispatcher) {
            val pipeline = PredictionPipeline(modelRunner)
            try {
                pipeline.execute(window.rawSignal)
            } catch (e: Exception) {
                PredictionResult(
                    status = QualityCheckResult.BAD_INPUT,
                    errorMessage = e.message ?: "Prediction failed"
                )
            }
        }
        val durationMs = (Monotonic.markNow() - timing).inWholeMilliseconds

        val featureMap = result.features?.mapIndexed { index, value ->
            val featureName = Group1V1Extractor.FEATURE_NAMES.getOrNull(index) ?: "feature_$index"
            featureName to value
        }?.toMap()

        withContext(mainDispatcher) {
            _uiState.update {
                it.copy(
                    predictionResult = result,
                    qualityCheckResult = result.status,
                    extractedFeatures = featureMap,
                    errorMessage = result.errorMessage,
                    inferenceDurationMs = durationMs
                )
            }
        }
    }

    override fun onCleared() {
        modelRunner.close()
    }

    class Factory(
        private val context: Context,
        private val modelRunner: OnnxModelRunner? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val appContext = context.applicationContext
            return MainViewModel(
                context = appContext,
                modelRepository = ModelRepository(appContext),
                demoRepository = DemoRepository(appContext),
                modelRunner = modelRunner ?: OnnxModelRunner(appContext)
            ) as T
        }
    }
}
