package com.example.myapplication.data

data class ModelPackage(
    val id: String,
    val metadata: Metadata,
    val sbpModelPath: String,
    val dbpModelPath: String
) {
    val isSupported: Boolean get() = metadata.isSupported
    val displayName: String get() = metadata.displayName
}
