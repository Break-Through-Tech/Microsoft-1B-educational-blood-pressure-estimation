package com.example.myapplication.signal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class SignalProcessingTest {

    private val delta = 1e-6

    @Test
    fun testStatsBasic() {
        val data = doubleArrayOf(1.0, 2.0, 3.0, 4.0, 5.0)

        // Mean: (1+2+3+4+5)/5 = 3.0
        assertEquals(3.0, Stats.mean(data), delta)

        // Population Std (ddof=0): sqrt(((4+1+0+1+4)/5)) = sqrt(2) ≈ 1.41421356
        assertEquals(Math.sqrt(2.0), Stats.std(data, ddof = 0), delta)

        // Skewness: symmetric data has 0 skewness
        assertEquals(0.0, Stats.skewness(data), delta)

        // Excess Kurtosis for [1,2,3,4,5]: m2=2, m4=(16+1+0+1+16)/5 = 34/5 = 6.8. m4/m2^2 - 3 = 6.8/4 - 3 = 1.7 - 3 = -1.3
        assertEquals(-1.3, Stats.excessKurtosis(data), delta)

        // Percentile (linear interpolation pos = p/100 * (n-1))
        // p=0 -> 1.0, p=50 -> 3.0, p=100 -> 5.0
        assertEquals(1.0, Stats.percentile(data, 0.0), delta)
        assertEquals(3.0, Stats.percentile(data, 50.0), delta)
        assertEquals(5.0, Stats.percentile(data, 100.0), delta)

        // IQR: p75 - p25. pos(75) = 0.75 * 4 = 3.0 -> value 4.0. pos(25) = 0.25 * 4 = 1.0 -> value 2.0. IQR = 2.0
        assertEquals(2.0, Stats.iqr(data), delta)
    }

    @Test
    fun testZeroCrossingRate() {
        // Signs: [-1, +1, -1, +1] -> 3 crossings / 3 = 1.0
        val alt = doubleArrayOf(-1.0, 1.0, -1.0, 1.0)
        assertEquals(1.0, Stats.zeroCrossingRate(alt), delta)

        // Exact 0 counts as +1.
        // Array: [0.0, -1.0, 1.0] -> signs: [+1, -1, +1] -> 2 crossings / 2 = 1.0
        val zeroArray = doubleArrayOf(0.0, -1.0, 1.0)
        assertEquals(1.0, Stats.zeroCrossingRate(zeroArray), delta)
    }

    @Test
    fun testPreprocessorValidationAndChecks() {
        // Bad size (624 instead of 625)
        val badSize = DoubleArray(624) { 100.0 }
        assertEquals(QualityCheckResult.BAD_INPUT, Preprocessor.process(badSize).status)

        // NaN value
        val nanSignal = DoubleArray(625) { 100.0 }
        nanSignal[10] = Double.NaN
        assertEquals(QualityCheckResult.BAD_INPUT, Preprocessor.process(nanSignal).status)

        // FLAT check (std == 0)
        val flatSignal = DoubleArray(625) { 100.0 }
        assertEquals(QualityCheckResult.FLAT, Preprocessor.process(flatSignal).status)

        // JUMP check (max diff > 5.0 in normalized signal)
        val jumpSignal = DoubleArray(625) { 100.0 }
        // Create a non-flat background so std > 0
        for (i in 0 until 625) {
            jumpSignal[i] = 100.0 + sin(2 * PI * i / 125.0)
        }
        // Introduce huge spike
        jumpSignal[300] += 500.0
        assertEquals(QualityCheckResult.JUMP, Preprocessor.process(jumpSignal).status)
    }

    @Test
    fun testGoldenSyntheticVector() {
        // Golden synthetic vector: raw[i] = 100.0 + 20.0 * sin(2*PI*1.2*i/125) + 5.0 * sin(2*PI*2.4*i/125 + 0.5) for i in 0..624
        val raw = DoubleArray(625)
        for (i in 0..624) {
            val t = i / 125.0
            raw[i] = 100.0 + 20.0 * sin(2 * PI * 1.2 * t) + 5.0 * sin(2 * PI * 2.4 * t + 0.5)
        }

        // 1. Preprocessor test
        val prepResult = Preprocessor.process(raw)
        assertEquals(QualityCheckResult.PASS, prepResult.status)
        assertNotNull(prepResult.normalizedSignal)

        val normalized = prepResult.normalizedSignal!!
        assertEquals(625, normalized.size)
        // Normalized signal should have mean ~ 0 and std ~ 1
        assertEquals(0.0, Stats.mean(normalized), delta)
        assertEquals(1.0, Stats.std(normalized, ddof = 0), delta)

        // 2. Group1V1Extractor test
        val extractor = Group1V1Extractor()
        val features = extractor.extract(normalized)

        assertEquals(18, features.size)
        val names = extractor.getFeatureNames()
        assertEquals(18, names.size)

        // Check PPG features
        assertEquals("ppg_mean", names[0])
        assertEquals(0.0, features[0], delta) // ppg_mean

        assertEquals("ppg_std", names[1])
        assertEquals(1.0, features[1], delta) // ppg_std

        // All features must be finite numbers (not NaN or Infinite)
        for (i in 0 until 18) {
            assertTrue("Feature $i (${names[i]}) must be finite", features[i].isFinite())
        }

        // Check feature order matches specification exactly:
        val expectedNames = listOf(
            "ppg_mean", "ppg_std", "ppg_skew", "ppg_kurt", "ppg_iqr", "ppg_zcr",
            "vpg_mean", "vpg_std", "vpg_skew", "vpg_kurt", "vpg_iqr", "vpg_zcr",
            "apg_mean", "apg_std", "apg_skew", "apg_kurt", "apg_iqr", "apg_zcr"
        )
        assertEquals(expectedNames, names)
    }
}
