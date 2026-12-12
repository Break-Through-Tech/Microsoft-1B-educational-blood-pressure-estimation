package com.example.myapplication.data

data class DemoWindow(
    val id: String,
    val name: String,
    val rawSignal: DoubleArray,
    val trueSbp: Double,
    val trueDbp: Double,
    val isSynthetic: Boolean = false
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as DemoWindow

        if (id != other.id) return false
        if (name != other.name) return false
        if (!rawSignal.contentEquals(other.rawSignal)) return false
        if (trueSbp != other.trueSbp) return false
        if (trueDbp != other.trueDbp) return false
        if (isSynthetic != other.isSynthetic) return false

        return true
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + name.hashCode()
        result = 31 * result + rawSignal.contentHashCode()
        result = 31 * result + trueSbp.hashCode()
        result = 31 * result + trueDbp.hashCode()
        result = 31 * result + isSynthetic.hashCode()
        return result
    }
}
