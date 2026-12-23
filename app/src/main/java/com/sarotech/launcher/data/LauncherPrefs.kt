package com.sarotech.launcher.data

import android.content.Context
import android.content.SharedPreferences

class LauncherPrefs(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("sarotech_launcher_prefs", Context.MODE_PRIVATE)

    var accentHex: String
        get() = prefs.getString("accent_hex", "#3B82F6") ?: "#3B82F6"
        set(value) = prefs.edit().putString("accent_hex", value).apply()

    var globalSaturation: Float
        get() = prefs.getFloat("global_saturation", 1.0f)
        set(value) = prefs.edit().putFloat("global_saturation", value).apply()

    var animDurationMs: Long
        get() = prefs.getLong("anim_duration_ms", 180L)
        set(value) = prefs.edit().putLong("anim_duration_ms", value).apply()

    fun getHomePackages(): MutableList<String> {
        val raw = prefs.getString("home_apps", "") ?: ""
        return if (raw.isBlank()) mutableListOf() else raw.split(",").toMutableList()
    }

    fun saveHomePackages(list: List<String>) {
        prefs.edit().putString("home_apps", list.distinct().joinToString(",")).apply()
    }

    fun getDockPackages(): MutableList<String> {
        val raw = prefs.getString("dock_apps", "") ?: ""
        return if (raw.isBlank()) mutableListOf() else raw.split(",").toMutableList()
    }

    fun saveDockPackages(list: List<String>) {
        prefs.edit().putString("dock_apps", list.distinct().take(4).joinToString(",")).apply()
    }
}
