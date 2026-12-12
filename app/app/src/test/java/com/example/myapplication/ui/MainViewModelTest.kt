package com.example.myapplication.ui

import com.example.myapplication.data.DemoRepository
import com.example.myapplication.data.DemoWindow
import com.example.myapplication.data.Metadata
import com.example.myapplication.data.ModelPackage
import com.example.myapplication.data.ModelRepository
import com.example.myapplication.inference.OnnxModelRunner
import com.example.myapplication.signal.QualityCheckResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val model1 = ModelPackage(
        id = "model_1",
        metadata = Metadata("model_1", "Model 1", "1.0", "Description 1", "LinearRegression", listOf("f1")),
        sbpModelPath = "models/model_1/sbp.onnx",
        dbpModelPath = "models/model_1/dbp.onnx"
    )

    private val model2 = ModelPackage(
        id = "model_2",
        metadata = Metadata("model_2", "Model 2", "2.0", "Description 2", "LinearRegression", listOf("f1")),
        sbpModelPath = "models/model_2/sbp.onnx",
        dbpModelPath = "models/model_2/dbp.onnx"
    )

    private val rawSignal1 = DoubleArray(625) { i ->
        val t = i / 125.0
        100.0 + 20.0 * sin(2 * PI * 1.2 * t) + 5.0 * sin(2 * PI * 2.4 * t + 0.5)
    }

    private val window1 = DemoWindow(
        id = "window_1",
        name = "Subject 1",
        rawSignal = rawSignal1,
        trueSbp = 120.0,
        trueDbp = 80.0
    )

    private val rawSignal2 = DoubleArray(625) { i ->
        val t = i / 125.0
        110.0 + 15.0 * sin(2 * PI * 1.1 * t) + 4.0 * sin(2 * PI * 2.2 * t + 0.3)
    }

    private val window2 = DemoWindow(
        id = "window_2",
        name = "Subject 2",
        rawSignal = rawSignal2,
        trueSbp = 135.0,
        trueDbp = 85.0
    )

    private val flatSignal = DoubleArray(625) { 100.0 }
    private val flatWindow = DemoWindow(
        id = "window_flat",
        name = "Flat Signal Subject",
        rawSignal = flatSignal,
        trueSbp = 0.0,
        trueDbp = 0.0
    )

    private class TestModelRepository(private val models: List<ModelPackage>) : ModelRepository(null) {
        override fun loadModelPackages(assetProvider: ((String) -> String?)?): List<ModelPackage> = models
    }

    private class TestDemoRepository(private val windows: List<DemoWindow>) : DemoRepository(null) {
        override fun loadDemoWindows(jsonContent: String?): List<DemoWindow> = windows
    }

    private class TestOnnxModelRunner : OnnxModelRunner(null) {
        override fun loadModelsFromAssets(sbpAssetPath: String, dbpAssetPath: String): Boolean = true
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(
        models: List<ModelPackage> = listOf(model1, model2),
        windows: List<DemoWindow> = listOf(window1, window2, flatWindow)
    ): MainViewModel {
        return MainViewModel(
            modelRepository = TestModelRepository(models),
            demoRepository = TestDemoRepository(windows),
            modelRunner = TestOnnxModelRunner(),
            ioDispatcher = testDispatcher,
            mainDispatcher = testDispatcher
        )
    }

    @Test
    fun testInitializationLoadsModelsAndWindows() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(2, state.availableModels.size)
        assertEquals(model1, state.selectedModel)

        assertEquals(3, state.availableWindows.size)
        assertEquals(window1, state.selectedWindow)

        assertEquals(QualityCheckResult.PASS, state.qualityCheckResult)
        assertNotNull(state.extractedFeatures)
        assertEquals(18, state.extractedFeatures?.size)
        assertNotNull(state.predictionResult)
    }

    @Test
    fun testSelectModelUpdatesSelectedModelAndRerunsPrediction() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.selectModel("model_2")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(model2, state.selectedModel)
        assertEquals(QualityCheckResult.PASS, state.qualityCheckResult)
        assertNotNull(state.extractedFeatures)
    }

    @Test
    fun testSelectDemoWindowUpdatesWindowResetsPlaybackAndRerunsPrediction() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.selectDemoWindow("window_2")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(window2, state.selectedWindow)
        assertEquals(QualityCheckResult.PASS, state.qualityCheckResult)
    }

    @Test
    fun testSelectRandomWindowPicksAvailableWindow() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.selectRandomWindow()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.availableWindows.contains(state.selectedWindow))
    }

    @Test
    fun testPredictNowTriggersPrediction() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.predictNow()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(QualityCheckResult.PASS, state.qualityCheckResult)
        assertNotNull(state.predictionResult)
    }

    @Test
    fun testPredictNowImmediatelyTriggersPrediction() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.predictNow()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(QualityCheckResult.PASS, state.qualityCheckResult)
    }

    @Test
    fun testFlatSignalQualityCheckFailureState() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.selectDemoWindow("window_flat")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(flatWindow, state.selectedWindow)
        assertEquals(QualityCheckResult.FLAT, state.qualityCheckResult)
    }
}
