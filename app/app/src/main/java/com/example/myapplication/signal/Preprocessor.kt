package com.example.myapplication.signal

import kotlin.math.abs

enum class QualityCheckResult {
    PASS,
    BAD_INPUT,
    FLAT,
    JUMP
}

data class PreprocessResult(
    val status: QualityCheckResult,
    val normalizedSignal: DoubleArray? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as PreprocessResult

        if (status != other.status) return false
        if (normalizedSignal != null) {
            if (other.normalizedSignal == null) return false
            if (!normalizedSignal.contentEquals(other.normalizedSignal)) return false
        } else if (other.normalizedSignal != null) return false

        return true
    }

    override fun hashCode(): Int {
        var result = status.hashCode()
        result = 31 * result + (normalizedSignal?.contentHashCode() ?: 0)
        return result
    }
}

object Preprocessor {
    const val REQUIRED_SIZE = 625
    const val MAX_JUMP_THRESHOLD = 5.0
    private const val FLAT_EPSILON = 1e-12

    fun process(raw: DoubleArray): PreprocessResult {
        // 1. Input validation: size == 625 and check finite
        if (raw.size != REQUIRED_SIZE) {
            return PreprocessResult(QualityCheckResult.BAD_INPUT)
        }
        for (v in raw) {
            if (v.isNaN() || v.isInfinite()) {
                return PreprocessResult(QualityCheckResult.BAD_INPUT)
            }
        }

        // 2. FLAT check (std ~ 0)
        val stdVal = Stats.std(raw, ddof = 0)
        if (stdVal < FLAT_EPSILON) {
            return PreprocessResult(QualityCheckResult.FLAT)
        }

        // 3. z-score normalization: (x - mean) / std
        val meanVal = Stats.mean(raw)
        val normalized = DoubleArray(REQUIRED_SIZE)
        for (i in 0 until REQUIRED_SIZE) {
            normalized[i] = (raw[i] - meanVal) / stdVal
        }

        // 4. JUMP check: max absolute diff > 5.0
        for (i in 0 until REQUIRED_SIZE - 1) {
            val diff = abs(normalized[i + 1] - normalized[i])
            if (diff > MAX_JUMP_THRESHOLD) {
                return PreprocessResult(QualityCheckResult.JUMP, normalized)
            }
        }

        return PreprocessResult(QualityCheckResult.PASS, normalized)
    }
}
