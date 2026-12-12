package com.example.myapplication.signal

interface FeatureExtractor {
    fun extract(ppg: DoubleArray): DoubleArray
    fun getFeatureNames(): List<String>
}
