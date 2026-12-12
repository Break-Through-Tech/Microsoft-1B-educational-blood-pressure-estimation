package com.example.myapplication.signal

class Group1V1Extractor : FeatureExtractor {

    companion object {
        val FEATURE_NAMES = listOf(
            "ppg_mean", "ppg_std", "ppg_skew", "ppg_kurt", "ppg_iqr", "ppg_zcr",
            "vpg_mean", "vpg_std", "vpg_skew", "vpg_kurt", "vpg_iqr", "vpg_zcr",
            "apg_mean", "apg_std", "apg_skew", "apg_kurt", "apg_iqr", "apg_zcr"
        )
    }

    override fun getFeatureNames(): List<String> = FEATURE_NAMES

    override fun extract(ppg: DoubleArray): DoubleArray {
        // Calculate VPG (1st derivative of PPG)
        val vpg = DoubleArray(ppg.size - 1)
        for (i in 0 until ppg.size - 1) {
            vpg[i] = ppg[i + 1] - ppg[i]
        }

        // Calculate APG (2nd derivative of PPG / 1st derivative of VPG)
        val apg = DoubleArray(vpg.size - 1)
        for (i in 0 until vpg.size - 1) {
            apg[i] = vpg[i + 1] - vpg[i]
        }

        val features = DoubleArray(18)

        // PPG stats (indices 0..5)
        features[0] = Stats.mean(ppg)
        features[1] = Stats.std(ppg, ddof = 0)
        features[2] = Stats.skewness(ppg)
        features[3] = Stats.excessKurtosis(ppg)
        features[4] = Stats.iqr(ppg)
        features[5] = Stats.zeroCrossingRate(ppg)

        // VPG stats (indices 6..11)
        features[6] = Stats.mean(vpg)
        features[7] = Stats.std(vpg, ddof = 0)
        features[8] = Stats.skewness(vpg)
        features[9] = Stats.excessKurtosis(vpg)
        features[10] = Stats.iqr(vpg)
        features[11] = Stats.zeroCrossingRate(vpg)

        // APG stats (indices 12..17)
        features[12] = Stats.mean(apg)
        features[13] = Stats.std(apg, ddof = 0)
        features[14] = Stats.skewness(apg)
        features[15] = Stats.excessKurtosis(apg)
        features[16] = Stats.iqr(apg)
        features[17] = Stats.zeroCrossingRate(apg)

        return features
    }
}
