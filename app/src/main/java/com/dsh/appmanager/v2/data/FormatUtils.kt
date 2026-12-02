package com.dsh.appmanager.v2.data

import android.content.Context
import android.os.Build
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FormatUtils {
    fun formatStorage(context: Context, bytes: Long): String {
        val gb = bytes / (1024.0 * 1024.0 * 1024.0)
        return String.format(Locale.US, "%.1f GB", gb)
    }

    fun formatFileSize(bytes: Long): String {
        return when {
            bytes < 1024 -> "${bytes} B"
            bytes < 1024 * 1024 -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
            bytes < 1024 * 1024 * 1024 -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
            else -> String.format(Locale.US, "%.1f GB", bytes / (1024.0 * 1024.0 * 1024.0))
        }
    }

    fun formatDuration(seconds: Int): String {
        val min = seconds / 60
        val sec = seconds % 60
        return String.format(Locale.US, "%02d:%02d", min, sec)
    }

    fun formatDurationMs(ms: Long): String {
        val totalSec = ms / 1000
        return formatDuration(totalSec.toInt())
    }

    fun formatDate(timestamp: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA)
        return sdf.format(Date(timestamp))
    }

    fun formatUptime(elapsedMs: Long): String {
        val totalSeconds = elapsedMs / 1000
        val days = totalSeconds / 86400
        val hours = (totalSeconds % 86400) / 3600
        val minutes = (totalSeconds % 3600) / 60
        return "${days} 天 ${hours} 小时 ${minutes} 分钟"
    }

    fun formatBatteryTemp(temperature: Int): String {
        return String.format(Locale.US, "%.1f°C", temperature / 10.0f)
    }

    fun formatRecordingName(): String {
        val sdf = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.CHINA)
        return "录音_${sdf.format(Date())}.m4a"
    }
}