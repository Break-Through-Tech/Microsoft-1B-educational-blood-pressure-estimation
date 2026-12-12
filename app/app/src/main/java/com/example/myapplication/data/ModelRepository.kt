package com.example.myapplication.data

import android.content.Context
import org.json.JSONObject

open class ModelRepository(private val context: Context? = null) {

    open fun loadModelPackages(assetProvider: ((String) -> String?)? = null): List<ModelPackage> {
        val packages = mutableListOf<ModelPackage>()

        if (assetProvider != null) {
            val metadataStr = assetProvider("models/linear_regression_v1/metadata.json")
            if (metadataStr != null) {
                val pkg = parseModelPackage("linear_regression_v1", metadataStr)
                if (pkg != null) packages.add(pkg)
            }
            return packages
        }

        val ctx = context ?: return packages
        try {
            val modelDirs = ctx.assets.list("models") ?: emptyArray()
            for (dir in modelDirs) {
                val metadataPath = "models/$dir/metadata.json"
                try {
                    val jsonStr = ctx.assets.open(metadataPath).bufferedReader().use { it.readText() }
                    val pkg = parseModelPackage(dir, jsonStr)
                    if (pkg != null) {
                        packages.add(pkg)
                    }
                } catch (_: Exception) {
                    // Skip directory if metadata.json does not exist or fails to parse
                }
            }
        } catch (_: Exception) {
            // Assets directory read error
        }

        return packages
    }

    fun parseModelPackage(dirName: String, jsonStr: String): ModelPackage? {
        return try {
            val json = JSONObject(jsonStr)
            val id = json.optString("id", dirName)
            val displayName = json.optString("display_name", json.optString("name", id))
            val modelType = json.optString("model_type", json.optString("algorithm", "linear_regression"))
            val inputType = json.optString("input_type", "features")
            val featureVersion = json.optString("feature_version", "group1_v1")

            val featureNamesList = mutableListOf<String>()
            val namesArray = json.optJSONArray("feature_names") ?: json.optJSONArray("inputFeatures")
            if (namesArray != null) {
                for (i in 0 until namesArray.length()) {
                    featureNamesList.add(namesArray.getString(i))
                }
            }

            var sbpFileName = "sbp.onnx"
            var dbpFileName = "dbp.onnx"

            val modelsObj = json.optJSONObject("models")
            if (modelsObj != null) {
                val sbpObj = modelsObj.optJSONObject("sbp")
                if (sbpObj != null && sbpObj.has("file")) {
                    sbpFileName = sbpObj.getString("file")
                }
                val dbpObj = modelsObj.optJSONObject("dbp")
                if (dbpObj != null && dbpObj.has("file")) {
                    dbpFileName = dbpObj.getString("file")
                }
            }

            var sbpMae: Double? = null
            var dbpMae: Double? = null
            var sbpBaselineMae: Double? = null
            var dbpBaselineMae: Double? = null

            val metricsObj = json.optJSONObject("test_metrics")
            if (metricsObj != null) {
                val sbpMetrics = metricsObj.optJSONObject("sbp")
                if (sbpMetrics != null) {
                    if (sbpMetrics.has("mae_mmhg")) sbpMae = sbpMetrics.getDouble("mae_mmhg")
                    if (sbpMetrics.has("baseline_mae_mmhg")) sbpBaselineMae = sbpMetrics.getDouble("baseline_mae_mmhg")
                }
                val dbpMetrics = metricsObj.optJSONObject("dbp")
                if (dbpMetrics != null) {
                    if (dbpMetrics.has("mae_mmhg")) dbpMae = dbpMetrics.getDouble("mae_mmhg")
                    if (dbpMetrics.has("baseline_mae_mmhg")) dbpBaselineMae = dbpMetrics.getDouble("baseline_mae_mmhg")
                }
            }

            val targetMetricsObj = metricsObj?.optJSONObject("test_metrics")
            var targetMeanArray: org.json.JSONArray? = null
            var targetStdArray: org.json.JSONArray? = null
            targetMetricsObj?.let {
                targetMeanArray = it.optJSONArray("target_mean")
                targetStdArray = it.optJSONArray("target_std")
            }
            // Fallback: check top-level JSON (e.g. resnet_v1/metadata.json)
            if (targetMeanArray == null) targetMeanArray = json.optJSONArray("target_mean")
            if (targetStdArray == null) targetStdArray = json.optJSONArray("target_std")

            var targetMean = doubleArrayOf()
            var targetStd = doubleArrayOf()
            targetMeanArray?.let { arr ->
                for (i in 0 until arr.length()) {
                    targetMean = DoubleArray(arr.length()) { i -> arr.getDouble(i) }
                }
            }
            targetStdArray?.let { arr ->
                for (i in 0 until arr.length()) {
                    targetStd = DoubleArray(arr.length()) { i -> arr.getDouble(i) }
                }
            }

            var isSupported = true
            var unsupportedReason: String? = null

            if (inputType != "features" && inputType != "raw_window") {
                isSupported = false
                unsupportedReason = "Unsupported input_type '$inputType' (only 'features' and 'raw_window' supported)"
            } else if (inputType == "features" && featureVersion != "group1_v1") {
                isSupported = false
                unsupportedReason = "Unsupported feature_version '$featureVersion' (only 'group1_v1' supported)"
            }

            val metadata = Metadata(
                id = id,
                displayName = displayName,
                modelType = modelType,
                inputType = inputType,
                featureVersion = featureVersion,
                featureNames = featureNamesList,
                sbpFile = sbpFileName,
                dbpFile = dbpFileName,
                sbpMae = sbpMae,
                dbpMae = dbpMae,
                sbpBaselineMae = sbpBaselineMae,
                dbpBaselineMae = dbpBaselineMae,
                isSupported = isSupported,
                unsupportedReason = unsupportedReason,
                targetMean = targetMean,
                targetStd = targetStd
            )

            ModelPackage(
                id = id,
                metadata = metadata,
                sbpModelPath = "models/$dirName/$sbpFileName",
                dbpModelPath = "models/$dirName/$dbpFileName"
            )
        } catch (_: Exception) {
            null
        }
    }
}