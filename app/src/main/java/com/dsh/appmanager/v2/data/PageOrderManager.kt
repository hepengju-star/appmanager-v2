package com.dsh.appmanager.v2.data

import android.content.Context
import android.content.SharedPreferences

data class PageInfo(
    val id: String,
    val title: String,
    val defaultOrder: Int
)

object PageOrderManager {
    private const val PREF_NAME = "page_order"
    private const val KEY_PAGE_COUNTS = "page_open_counts"
    private const val KEY_MANUAL_ORDER = "manual_page_order"
    private const val KEY_IS_MANUAL = "is_manual_order"

    val defaultPages = listOf(
        PageInfo("cleaner", "清理", 0),
        PageInfo("appmanager", "应用管理", 1),
        PageInfo("quicksettings", "快捷设置", 2),
        PageInfo("weather", "天气", 3),
        PageInfo("filemanager", "文件管理", 4),
        PageInfo("clock", "时钟", 5),
        PageInfo("freeze", "冻结", 6),
        PageInfo("deviceinfo", "设备信息", 7),
        PageInfo("recorder", "录音", 8),
        PageInfo("shell", "Shell", 9),
    )

    fun getOpenCounts(context: Context): Map<String, Int> {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val json = prefs.getString(KEY_PAGE_COUNTS, null) ?: return emptyMap()
        return try {
            com.google.gson.Gson().fromJson(json, object : com.google.gson.reflect.TypeToken<Map<String, Int>>() {}.type)
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun incrementOpen(context: Context, pageId: String) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val counts = getOpenCounts(context).toMutableMap()
        counts[pageId] = (counts[pageId] ?: 0) + 1
        prefs.edit().putString(KEY_PAGE_COUNTS, com.google.gson.Gson().toJson(counts)).apply()
    }

    fun getPageOrder(context: Context): List<String> {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val isManual = prefs.getBoolean(KEY_IS_MANUAL, false)

        if (isManual) {
            val json = prefs.getString(KEY_MANUAL_ORDER, null)
            if (json != null) {
                return try {
                    com.google.gson.Gson().fromJson(json, object : com.google.gson.reflect.TypeToken<List<String>>() {}.type)
                } catch (_: Exception) {
                    getAutoOrder(context)
                }
            }
        }
        return getAutoOrder(context)
    }

    private fun getAutoOrder(context: Context): List<String> {
        val counts = getOpenCounts(context)
        val allPages = defaultPages.map { it.id }
        val pagesWithCounts = allPages.sortedByDescending { counts[it] ?: 0 }
        return pagesWithCounts
    }

    fun saveManualOrder(context: Context, order: List<String>) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_MANUAL_ORDER, com.google.gson.Gson().toJson(order))
            .putBoolean(KEY_IS_MANUAL, true)
            .apply()
    }

    fun resetToAutoSort(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_IS_MANUAL, false).remove(KEY_MANUAL_ORDER).apply()
    }

    fun isManualOrder(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_IS_MANUAL, false)
    }
}