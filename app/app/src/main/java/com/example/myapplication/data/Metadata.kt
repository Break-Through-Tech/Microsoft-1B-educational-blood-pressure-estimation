package com.example.myapplication.data

data class Metadata(
    val id: String,
    val displayName: String,
    val modelType: String = "linear_regression",
    val inputType: String = "features",
    val featureVersion: String = "group1_v1",
    val featureNames: List<String> = emptyList(),
    val sbpFile: String = "sbp.onnx",
    val dbpFile: String = "dbp.onnx",
    val sbpOutputIndex: Int = 0,
    val dbpOutputIndex: Int = 1,
    val sbpMae: Double? = null,
    val dbpMae: Double? = null,
    val sbpBaselineMae: Double? = null,
    val dbpBaselineMae: Double? = null,
    val isSupported: Boolean = true,
    val unsupportedReason: String? = null,
    val targetMean: DoubleArray = doubleArrayOf(),
    val targetStd: DoubleArray = doubleArrayOf()
)
