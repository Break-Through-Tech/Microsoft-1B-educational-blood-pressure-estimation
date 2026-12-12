package com.example.myapplication.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class DataLayerTest {

    @Test
    fun testModelRepositoryParsing() {
        val repo = ModelRepository()
        val jsonStr = """
            {
              "id": "linear_regression_v1",
              "name": "Linear Regression Baseline V1",
              "version": "1.0.0",
              "description": "Baseline linear regression model",
              "algorithm": "LinearRegression",
              "inputFeatures": ["f1", "f2", "f3"]
            }
        """.trimIndent()

        val pkg = repo.parseModelPackage("linear_regression_v1", jsonStr)
        assertNotNull(pkg)
        assertEquals("linear_regression_v1", pkg!!.id)
        assertEquals("Linear Regression Baseline V1", pkg.metadata.displayName)
        assertEquals(3, pkg.metadata.featureNames.size)
        assertEquals("models/linear_regression_v1/sbp.onnx", pkg.sbpModelPath)
        assertEquals("models/linear_regression_v1/dbp.onnx", pkg.dbpModelPath)
    }

    @Test
    fun testDemoRepositoryParsing() {
        val repo = DemoRepository()
        val rawSignal = DoubleArray(625) { 100.0 + it.toDouble() }
        val signalStr = rawSignal.joinToString(",")

        val jsonStr = """
            [
              {
                "id": "window_001",
                "name": "Subject 1",
                "trueSbp": 120.0,
                "trueDbp": 80.0,
                "rawSignal": [$signalStr]
              }
            ]
        """.trimIndent()

        val windows = repo.loadDemoWindows(jsonStr)
        assertEquals(1, windows.size)
        val window = windows[0]
        assertEquals("window_001", window.id)
        assertEquals("Subject 1", window.name)
        assertEquals(120.0, window.trueSbp, 1e-6)
        assertEquals(80.0, window.trueDbp, 1e-6)
        assertEquals(625, window.rawSignal.size)
        assertEquals(100.0, window.rawSignal[0], 1e-6)
    }

    @Test
    fun generateAndVerifyWindowsJsonAsset() {
        val window1Signal = (0 until 625).map { i ->
            val t = i / 125.0
            100.0 + 20.0 * kotlin.math.sin(2 * kotlin.math.PI * 1.2 * t) + 5.0 * kotlin.math.sin(2 * kotlin.math.PI * 2.4 * t + 0.5)
        }

        val window2Signal = (0 until 625).map { i ->
            val t = i / 125.0
            105.0 + 22.0 * kotlin.math.sin(2 * kotlin.math.PI * 1.1 * t + 0.3) + 4.0 * kotlin.math.sin(2 * kotlin.math.PI * 2.2 * t + 0.7)
        }

        fun formatSignal(signal: List<Double>): String {
            return signal.joinToString(separator = ", ") { String.format(java.util.Locale.US, "%.4f", it) }
        }

        val json = """
[
  {
    "id": "demo_window_001",
    "name": "Subject 101 - Normal Blood Pressure",
    "trueSbp": 118.5,
    "trueDbp": 76.2,
    "rawSignal": [ ${formatSignal(window1Signal)} ]
  },
  {
    "id": "demo_window_002",
    "name": "Subject 102 - Stage 1 Hypertension",
    "trueSbp": 135.0,
    "trueDbp": 86.5,
    "rawSignal": [ ${formatSignal(window2Signal)} ]
  }
]
        """.trimIndent()

        val assetFile = java.io.File("src/main/assets/demo/windows.json")
        if (assetFile.parentFile?.exists() != true) {
            assetFile.parentFile?.mkdirs()
        }
        assetFile.writeText(json)

        val repo = DemoRepository()
        val loaded = repo.loadDemoWindows(json)
        assertEquals(2, loaded.size)
        assertEquals(625, loaded[0].rawSignal.size)
        assertEquals(625, loaded[1].rawSignal.size)
    }
}
