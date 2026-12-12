package com.example.myapplication.inference

import com.example.myapplication.signal.QualityCheckResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class InferenceEngineTest {

    @Test
    fun testOnnxModelRunnerMissingModels() {
        val runner = OnnxModelRunner()
        val dummyFeatures = DoubleArray(18) { 1.0 }

        val result = runner.predict(dummyFeatures)
        assertEquals(QualityCheckResult.PASS, result.status)
        assertNull(result.sbp)
        assertNull(result.dbp)
        assertNotNull(result.errorMessage)
        assertNotNull(result.features)
        assertEquals(18, result.features!!.size)
    }

    @Test
    fun testPredictionPipelinePreprocessFailure() {
        val runner = OnnxModelRunner()
        val pipeline = PredictionPipeline(runner)

        // Bad size signal
        val badSignal = DoubleArray(100)
        val result = pipeline.execute(badSignal)
        assertEquals(QualityCheckResult.BAD_INPUT, result.status)
        assertNull(result.sbp)
        assertNull(result.dbp)
    }

    @Test
    fun testPredictionPipelineSuccessFlowWithMissingModelGracefulHandling() {
        val runner = OnnxModelRunner()
        val pipeline = PredictionPipeline(runner)

        val rawSignal = DoubleArray(625)
        for (i in 0 until 625) {
            val t = i / 125.0
            rawSignal[i] = 100.0 + 20.0 * sin(2 * PI * 1.2 * t) + 5.0 * sin(2 * PI * 2.4 * t + 0.5)
        }

        val result = pipeline.execute(rawSignal)
        assertEquals(QualityCheckResult.PASS, result.status)
        assertNotNull(result.features)
        assertEquals(18, result.features!!.size)
        // Since onnx model files are missing, sbp & dbp are null and errorMessage describes missing models
        assertNull(result.sbp)
        assertNull(result.dbp)
        assertNotNull(result.errorMessage)
    }
}
