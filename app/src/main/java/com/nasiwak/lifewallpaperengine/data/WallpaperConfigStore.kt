package com.nasiwak.lifewallpaperengine.data

import android.content.Context
import com.nasiwak.lifewallpaperengine.model.WallpaperConfig
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object WallpaperConfigStore {
    private const val PREFS_NAME = "life_wallpaper_engine"
    private const val KEY_CONFIG = "config"

    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    fun load(context: Context): WallpaperConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_CONFIG, null) ?: return WallpaperConfig()
        return try {
            json.decodeFromString<WallpaperConfig>(raw)
        } catch (e: Exception) {
            WallpaperConfig()
        }
    }

    fun save(context: Context, config: WallpaperConfig) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val jsonString = json.encodeToString(config)
        prefs.edit().putString(KEY_CONFIG, jsonString).apply()
    }
}
