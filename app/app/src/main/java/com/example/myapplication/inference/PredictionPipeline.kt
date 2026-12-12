package com.example.myapplication.inference

import android.util.Log
import com.example.myapplication.data.PredictionResult
import com.example.myapplication.signal.Group1V1Extractor
import com.example.myapplication.signal.Preprocessor
import com.example.myapplication.signal.QualityCheckResult

class PredictionPipeline(
    private val modelRunner: OnnxModelRunner,
    private val featureExtractor: Group1V1Extractor = Group1V1Extractor()
) {
    companion object {
        private const val TAG = "PredictionPipeline"
    }

    fun execute(rawSignal: DoubleArray): PredictionResult {
        Log.d(TAG, "execute: input size=${rawSignal.size}, mean=${rawSignal.average()}, min=${rawSignal.minOrNull()}, max=${rawSignal.maxOrNull()}")
        // Step 1: Preprocessing
        val preprocessResult = Preprocessor.process(rawSignal)
        Log.d(TAG, "execute: preprocess status=${preprocessResult.status}")
        if (preprocessResult.status != QualityCheckResult.PASS || preprocessResult.normalizedSignal == null) {
            return PredictionResult(
                status = preprocessResult.status,
                sbp = null,
                dbp = null,
                errorMessage = "Preprocessing failed with quality check status: ${preprocessResult.status}"
            )
        }

        // Step 2: Route based on model input type
        val inputType = modelRunner.metadata?.inputType ?: "unknown"
        Log.d(TAG, "execute: model inputType=$inputType")
        if (inputType == "raw_window") {
            return modelRunner.predictRaw(rawSignal)
        }

        // Step 2: Feature Extraction (feature-based models)
        val features = featureExtractor.extract(preprocessResult.normalizedSignal)
        Log.d(TAG, "execute: extracted ${features.size} features")

        // Step 3: ONNX Inference Execution
        return modelRunner.predict(features)
    }
}
