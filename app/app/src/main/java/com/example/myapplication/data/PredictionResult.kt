package com.example.myapplication.data

import com.example.myapplication.signal.QualityCheckResult

data class PredictionResult(
    val status: QualityCheckResult,
    val sbp: Double? = null,
    val dbp: Double? = null,
    val errorMessage: String? = null,
    val features: DoubleArray? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as PredictionResult

        if (status != other.status) return false
        if (sbp != other.sbp) return false
        if (dbp != other.dbp) return false
        if (errorMessage != other.errorMessage) return false
        if (features != null) {
            if (other.features == null) return false
            if (!features.contentEquals(other.features)) return false
        } else if (other.features != null) return false

        return true
    }

    override fun hashCode(): Int {
        var result = status.hashCode()
        result = 31 * result + (sbp?.hashCode() ?: 0)
        result = 31 * result + (dbp?.hashCode() ?: 0)
        result = 31 * result + (errorMessage?.hashCode() ?: 0)
        result = 31 * result + (features?.contentHashCode() ?: 0)
        return result
    }
}
