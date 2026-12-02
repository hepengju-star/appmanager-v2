package com.dsh.appmanager.v2.data

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class WeatherCacheEntry(
    val cityId: String,
    val cityName: String,
    val data: String, // JSON string
    val timestamp: Long
)

object WeatherCache {
    private const val PREF_NAME = "weather_cache"
    private const val CACHE_TTL_MS = 30 * 60 * 1000L // 30 minutes

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    fun get(context: Context, cityId: String): String? {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val json = prefs.getString("cache_$cityId", null) ?: return null
        val entry = Gson().fromJson(json, WeatherCacheEntry::class.java)
        val now = System.currentTimeMillis()
        if (now - entry.timestamp > CACHE_TTL_MS) return null
        return entry.data
    }

    fun put(context: Context, cityId: String, cityName: String, data: String) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val entry = WeatherCacheEntry(cityId, cityName, data, System.currentTimeMillis())
        prefs.edit().putString("cache_$cityId", Gson().toJson(entry)).apply()
    }

    fun getTimestamp(context: Context, cityId: String): Long {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val json = prefs.getString("cache_$cityId", null) ?: return 0
        val entry = Gson().fromJson(json, WeatherCacheEntry::class.java)
        return entry.timestamp
    }

    fun fetch(context: Context, host: String, key: String, path: String): String? {
        val url = "https://$host$path"
        val request = Request.Builder().url(url).build()
        return try {
            val response = client.newCall(request).execute()
            if (response.isSuccessful) response.body?.string() else null
        } catch (_: Exception) {
            null
        }
    }
}