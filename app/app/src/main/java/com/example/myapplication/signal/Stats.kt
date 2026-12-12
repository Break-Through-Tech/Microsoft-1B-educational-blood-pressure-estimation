package com.example.myapplication.signal

import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Pure Kotlin statistical utilities for signal processing.
 * All computations use double precision.
 */
object Stats {

    fun mean(data: DoubleArray): Double {
        if (data.isEmpty()) return 0.0
        var sum = 0.0
        for (x in data) {
            sum += x
        }
        return sum / data.size
    }

    fun std(data: DoubleArray, ddof: Int = 0): Double {
        if (data.size <= ddof) return 0.0
        val m = mean(data)
        var sumSq = 0.0
        for (x in data) {
            val diff = x - m
            sumSq += diff * diff
        }
        val variance = sumSq / (data.size - ddof)
        return sqrt(variance)
    }

    fun skewness(data: DoubleArray): Double {
        if (data.isEmpty()) return 0.0
        val m = mean(data)
        var m2Sum = 0.0
        var m3Sum = 0.0
        for (x in data) {
            val diff = x - m
            m2Sum += diff * diff
            m3Sum += diff * diff * diff
        }
        val m2 = m2Sum / data.size
        val m3 = m3Sum / data.size
        if (m2 == 0.0) return 0.0
        return m3 / m2.pow(1.5)
    }

    fun excessKurtosis(data: DoubleArray): Double {
        if (data.isEmpty()) return 0.0
        val m = mean(data)
        var m2Sum = 0.0
        var m4Sum = 0.0
        for (x in data) {
            val diff = x - m
            val diffSq = diff * diff
            m2Sum += diffSq
            m4Sum += diffSq * diffSq
        }
        val m2 = m2Sum / data.size
        val m4 = m4Sum / data.size
        if (m2 == 0.0) return 0.0
        return (m4 / (m2 * m2)) - 3.0
    }

    fun percentile(data: DoubleArray, p: Double): Double {
        if (data.isEmpty()) return 0.0
        if (data.size == 1) return data[0]
        val sorted = data.sortedArray()
        val n = sorted.size
        val pos = (p / 100.0) * (n - 1)
        val index = pos.toInt()
        if (index >= n - 1) return sorted[n - 1]
        if (index < 0) return sorted[0]
        val fraction = pos - index
        return sorted[index] + fraction * (sorted[index + 1] - sorted[index])
    }

    fun iqr(data: DoubleArray): Double {
        return percentile(data, 75.0) - percentile(data, 25.0)
    }

    fun zeroCrossingRate(data: DoubleArray): Double {
        if (data.size < 2) return 0.0
        var count = 0
        for (i in 0 until data.size - 1) {
            val sign1 = if (data[i] >= 0.0) 1 else -1
            val sign2 = if (data[i + 1] >= 0.0) 1 else -1
            if (sign1 != sign2) {
                count++
            }
        }
        return count.toDouble() / (data.size - 1)
    }
}
