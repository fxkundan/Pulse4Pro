package com.pulse4pro.buds.data

import android.content.Context
import com.pulse4pro.buds.model.EqPreset
import com.pulse4pro.buds.model.NoiseControlMode
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lightweight local persistence using SharedPreferences + org.json (zero extra dependencies).
 */
class PreferencesRepository(context: Context) {
    private val prefs = context.getSharedPreferences("pulse4pro_prefs", Context.MODE_PRIVATE)

    fun saveCustomPresets(presets: List<EqPreset>) {
        val arr = JSONArray()
        for (p in presets) {
            val obj = JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("tag", p.tag)
                put("gains", JSONArray(p.gainsDb.map { it.toDouble() }))
            }
            arr.put(obj)
        }
        prefs.edit().putString(KEY_CUSTOM_PRESETS, arr.toString()).apply()
    }

    fun loadCustomPresets(): List<EqPreset> {
        val raw = prefs.getString(KEY_CUSTOM_PRESETS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                val gainsArr = obj.getJSONArray("gains")
                EqPreset(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    tag = obj.optString("tag", "Custom"),
                    gainsDb = List(gainsArr.length()) { g -> gainsArr.getDouble(g).toFloat() },
                    isCustom = true
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveLastNoiseMode(mode: NoiseControlMode) {
        prefs.edit().putInt(KEY_NOISE_MODE, mode.wireValue).apply()
    }

    fun loadLastNoiseMode(): NoiseControlMode =
        NoiseControlMode.fromWire(prefs.getInt(KEY_NOISE_MODE, NoiseControlMode.ADAPTIVE.wireValue))

    fun saveActiveEq(presetId: String, bands: List<Float>) {
        val arr = JSONArray(bands.map { it.toDouble() })
        prefs.edit()
            .putString(KEY_ACTIVE_PRESET_ID, presetId)
            .putString(KEY_ACTIVE_BANDS, arr.toString())
            .apply()
    }

    fun loadActivePresetId(): String? = prefs.getString(KEY_ACTIVE_PRESET_ID, null)

    fun loadActiveBands(): List<Float>? {
        val raw = prefs.getString(KEY_ACTIVE_BANDS, null) ?: return null
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { arr.getDouble(it).toFloat() }
        }.getOrNull()
    }

    fun saveLastDeviceAddress(address: String?) {
        prefs.edit().putString(KEY_LAST_ADDRESS, address).apply()
    }

    fun loadLastDeviceAddress(): String? = prefs.getString(KEY_LAST_ADDRESS, null)

    companion object {
        private const val KEY_CUSTOM_PRESETS = "custom_eq_presets"
        private const val KEY_NOISE_MODE = "last_noise_mode"
        private const val KEY_ACTIVE_PRESET_ID = "active_eq_preset_id"
        private const val KEY_ACTIVE_BANDS = "active_eq_bands"
        private const val KEY_LAST_ADDRESS = "last_bt_address"
    }
}
