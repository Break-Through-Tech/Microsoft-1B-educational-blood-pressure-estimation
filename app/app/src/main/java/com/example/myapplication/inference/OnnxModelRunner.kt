package com.example.myapplication.inference

import android.content.Context
import android.util.Log
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import com.example.myapplication.data.Metadata
import com.example.myapplication.data.PredictionResult
import com.example.myapplication.signal.QualityCheckResult
import java.nio.FloatBuffer

open class OnnxModelRunner(private val context: Context? = null) : AutoCloseable {
    companion object {
        private const val FLAT_EPSILON = 1e-12
        private const val TAG = "OnnxModelRunner"
    }

    private var env: OrtEnvironment? = null
    private var sbpSession: OrtSession? = null
    private var dbpSession: OrtSession? = null
    private var isLoaded = false
    var loadError: String? = null
        private set

    /** Metadata from the ONNX model's metadata.json */
    var metadata: Metadata? = null

    init {
        try {
            env = OrtEnvironment.getEnvironment()
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to initialize OrtEnvironment", e)
            loadError = "Failed to initialize OrtEnvironment: ${e.message}"
        }
    }

    open fun loadModelsFromAssets(sbpAssetPath: String, dbpAssetPath: String): Boolean {
        val currentEnv = env ?: run {
            loadError = "OrtEnvironment not initialized"
            return false
        }
        val ctx = context ?: run {
            loadError = "Context is null"
            return false
        }

        try {
            val sbpBytes = ctx.assets.open(sbpAssetPath).use { it.readBytes() }
            Log.d(TAG, "loadModelsFromAssets: loading SBP from $sbpAssetPath (${sbpBytes.size} bytes)")
            sbpSession = currentEnv.createSession(sbpBytes, OrtSession.SessionOptions())
            Log.d(TAG, "loadModelsFromAssets: SBP session created")
        } catch (e: Throwable) {
            loadError = "SBP ONNX model file not found or invalid: $sbpAssetPath (${e.message})"
            Log.e(TAG, "loadModelsFromAssets: SBP load failed", e)
            isLoaded = false
            return false
        }

        try {
            val dbpBytes = ctx.assets.open(dbpAssetPath).use { it.readBytes() }
            Log.d(TAG, "loadModelsFromAssets: loading DBP from $dbpAssetPath (${dbpBytes.size} bytes)")
            dbpSession = currentEnv.createSession(dbpBytes, OrtSession.SessionOptions())
            Log.d(TAG, "loadModelsFromAssets: DBP session created")
        } catch (e: Throwable) {
            loadError = "DBP ONNX model file not found or invalid: $dbpAssetPath (${e.message})"
            Log.e(TAG, "loadModelsFromAssets: DBP load failed", e)
            isLoaded = false
            return false
        }

        isLoaded = true
        loadError = null
        Log.d(TAG, "loadModelsFromAssets: both models loaded successfully, metadata.inputType=${metadata?.inputType}")
        return true
    }

    /** Predict using raw 625-sample PPG window (for raw_window input_type models). */
    fun predictRaw(samples: DoubleArray): PredictionResult {
        if (!isLoaded || sbpSession == null || dbpSession == null) {
            return PredictionResult(
                status = QualityCheckResult.PASS,
                sbp = null,
                dbp = null,
                errorMessage = loadError ?: "ONNX models not loaded. Model files missing or uninitialized."
            )
        }

        val currentEnv = env ?: return PredictionResult(
            status = QualityCheckResult.PASS,
            sbp = null,
            dbp = null,
            errorMessage = "OrtEnvironment unavailable"
        )

        try {
            // Z-score the raw window
            val mean = samples.average()
            val std = Math.sqrt(samples.map { (it - mean) * it }.sum() / samples.size)
            if (std < FLAT_EPSILON) {
                return PredictionResult(
                    status = QualityCheckResult.FLAT,
                    errorMessage = "Flat window (std ~ 0)"
                )
            }

            val normalized = samples.map { (it - mean) / std }
            val inputBuffer = FloatBuffer.wrap(FloatArray(normalized.size) { i -> normalized[i].toFloat() })
            val tensor = OnnxTensor.createTensor(currentEnv, inputBuffer, longArrayOf(1, 1, 625))

            // Determine output indices from metadata (default: 0 for SBP, 1 for DBP)
            val sbpIdx = metadata?.sbpOutputIndex ?: 0
            val dbpIdx = metadata?.dbpOutputIndex ?: 1

            val sbpVal = runInference(sbpSession!!, tensor, sbpIdx)
            val dbpVal = runInference(dbpSession!!, tensor, dbpIdx)

            tensor.close()

            // Log raw inference outputs
            val sbpRaw = sbpVal
            val dbpRaw = dbpVal
            Log.d(TAG, "predictRaw: raw ONNX outputs sbp=$sbpRaw dbp=$dbpRaw")

            // Denormalize using metadata stats (skip when arrays are empty — no-op)
            val currentMetadata = metadata
            val targetMean = currentMetadata?.targetMean
            val targetStd = metadata?.targetStd

            Log.d(TAG, "predictRaw: metadata.targetMean=${targetMean?.contentToString()} targetStd=${targetStd?.contentToString()}")

            val sbpDenorm = if (targetMean != null && targetMean.size > 0 && targetStd != null && targetStd.size > 0) {
                sbpVal * targetStd[0] + targetMean[0]
            } else {
                sbpVal
            }
            val dbpDenorm = if (targetMean != null && targetMean.size > 1 && targetStd != null && targetStd.size > 1) {
                dbpVal * targetStd[1] + targetMean[1]
            } else {
                dbpVal
            }

            Log.d(TAG, "predictRaw: denormalized sbp=$sbpDenorm dbp=$dbpDenorm (raw sbp=$sbpRaw dbp=$dbpRaw)")

            return PredictionResult(
                status = QualityCheckResult.PASS,
                sbp = sbpDenorm,
                dbp = dbpDenorm
            )
        } catch (e: Throwable) {
            return PredictionResult(
                status = QualityCheckResult.PASS,
                sbp = null,
                dbp = null,
                errorMessage = "Inference execution error: ${e.message}"
            )
        }
    }

    open fun predict(features: DoubleArray): PredictionResult {
        if (features.size != 18) {
            return PredictionResult(
                status = QualityCheckResult.BAD_INPUT,
                errorMessage = "Expected 18 features, got ${features.size}"
            )
        }

        if (!isLoaded || sbpSession == null || dbpSession == null) {
            return PredictionResult(
                status = QualityCheckResult.PASS,
                sbp = null,
                dbp = null,
                errorMessage = loadError ?: "ONNX models not loaded. Model files missing or uninitialized.",
                features = features
            )
        }

        val currentEnv = env ?: return PredictionResult(
            status = QualityCheckResult.PASS,
            sbp = null,
            dbp = null,
            errorMessage = "OrtEnvironment unavailable",
            features = features
        )

        try {
            val floatFeatures = FloatArray(18) { features[it].toFloat() }
            val inputBuffer = FloatBuffer.wrap(floatFeatures)
            val tensor = OnnxTensor.createTensor(currentEnv, inputBuffer, longArrayOf(1, 18))

            val sbpIdx = metadata?.sbpOutputIndex ?: 0
            val dbpIdx = if (metadata == null || metadata?.inputType == "features") 0 else metadata?.dbpOutputIndex ?: 1

            val sbpVal = runInference(sbpSession!!, tensor, sbpIdx)
            val dbpVal = runInference(dbpSession!!, tensor, dbpIdx)

            // Log raw inference outputs
            val sbpRaw = sbpVal
            val dbpRaw = dbpVal
            Log.d(TAG, "predict: raw ONNX outputs sbp=$sbpRaw dbp=$dbpRaw")

            // Denormalize using metadata stats (skip when arrays are empty — no-op)
            val currentMetadata = metadata
            val targetMean = currentMetadata?.targetMean
            val targetStd = metadata?.targetStd

            Log.d(TAG, "predict: metadata.targetMean=${targetMean?.contentToString()} targetStd=${targetStd?.contentToString()}")

            val sbpDenorm = if (targetMean != null && targetMean.size > 0 && targetStd != null && targetStd.size > 0) {
                sbpVal * targetStd[0] + targetMean[0]
            } else {
                sbpVal
            }
            val dbpDenorm = if (targetMean != null && targetMean.size > 1 && targetStd != null && targetStd.size > 1) {
                dbpVal * targetStd[1] + targetMean[1]
            } else {
                dbpVal
            }

            Log.d(TAG, "predict: denormalized sbp=$sbpDenorm dbp=$dbpDenorm (raw sbp=$sbpRaw dbp=$dbpRaw)")

            return PredictionResult(
                status = QualityCheckResult.PASS,
                sbp = sbpDenorm,
                dbp = dbpDenorm,
                features = features
            )
        } catch (e: Throwable) {
            Log.e(TAG, "predict: inference execution error", e)
            return PredictionResult(
                status = QualityCheckResult.PASS,
                sbp = null,
                dbp = null,
                errorMessage = "Inference execution error: ${e.message}",
                features = features
            )
        }
    }

    private fun runInference(session: OrtSession, inputTensor: OnnxTensor, outputIndex: Int): Double {
        val inputName = session.inputNames.iterator().next()
        val results = session.run(mapOf(inputName to inputTensor))
        val outputValue = results.get(0).value

        return extractOutputDouble(outputValue, outputIndex)
    }

    private fun extractOutputDouble(outputValue: Any?, outputIndex: Int = 0): Double {
        return when (outputValue) {
            is Array<*> -> {
                if (outputValue.isEmpty()) throw IllegalArgumentException("Output array is empty")
                extractOutputDouble(outputValue[0], outputIndex)
            }
            is FloatArray -> {
                if (outputValue.size <= outputIndex) throw IllegalArgumentException("Output FloatArray size ${outputValue.size} <= outputIndex $outputIndex")
                outputValue[outputIndex].toDouble()
            }
            is DoubleArray -> {
                if (outputValue.size <= outputIndex) throw IllegalArgumentException("Output DoubleArray size ${outputValue.size} <= outputIndex $outputIndex")
                outputValue[outputIndex]
            }
            is Float -> outputValue.toDouble()
            is Double -> outputValue
            is Number -> outputValue.toDouble()
            else -> throw IllegalArgumentException("Unsupported output tensor type: ${outputValue?.javaClass}")
        }
    }

    override fun close() {
        try {
            sbpSession?.close()
            dbpSession?.close()
            env?.close()
        } catch (_: Throwable) {}
    }
}
