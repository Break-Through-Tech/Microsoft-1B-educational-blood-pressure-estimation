package com.example.myapplication.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

open class DemoRepository(private val context: Context? = null) {

    open fun loadDemoWindows(jsonContent: String? = null): List<DemoWindow> {
        val windows = mutableListOf<DemoWindow>()
        val rawJson = jsonContent ?: run {
            context?.assets?.open("demo/windows.json")?.bufferedReader()?.use { it.readText() }
        } ?: return windows

        try {
            var jsonArray: JSONArray? = null
            var isSynthetic = false

            val trimmed = rawJson.trim()
            if (trimmed.startsWith("{")) {
                val jsonObj = JSONObject(trimmed)
                isSynthetic = jsonObj.optBoolean("synthetic", false)
                jsonArray = jsonObj.optJSONArray("windows")
            } else if (trimmed.startsWith("[")) {
                jsonArray = JSONArray(trimmed)
            }

            if (jsonArray == null) return windows

            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val id = obj.optString("id", "window_$i")

                var name = obj.optString("name", "")
                if (name.isEmpty()) {
                    val record = obj.optInt("record", -1)
                    val windowIdx = obj.optInt("window", -1)
                    name = if (record != -1 && windowIdx != -1) {
                        "Record $record, Window $windowIdx"
                    } else {
                        "Demo Window #${i + 1}"
                    }
                }

                val trueSbp = if (obj.has("true_sbp")) obj.getDouble("true_sbp") else obj.optDouble("trueSbp", 0.0)
                val trueDbp = if (obj.has("true_dbp")) obj.getDouble("true_dbp") else obj.optDouble("trueDbp", 0.0)

                val signalArray = obj.optJSONArray("ppg") ?: obj.optJSONArray("rawSignal")
                if (signalArray != null) {
                    val rawSignal = DoubleArray(signalArray.length())
                    for (j in 0 until signalArray.length()) {
                        rawSignal[j] = signalArray.getDouble(j)
                    }

                    windows.add(
                        DemoWindow(
                            id = id,
                            name = name,
                            rawSignal = rawSignal,
                            trueSbp = trueSbp,
                            trueDbp = trueDbp,
                            isSynthetic = isSynthetic
                        )
                    )
                }
            }
        } catch (_: Exception) {
            // Return any successfully parsed windows or empty list
        }

        return windows
    }
}
