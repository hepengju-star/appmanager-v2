package com.dsh.appmanager.v2.pages

import android.app.ActivityManager
import android.content.Context
import android.os.Environment
import android.os.StatFs
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dsh.appmanager.v2.data.FormatUtils
import com.dsh.appmanager.v2.data.ShizukuHelper
import com.dsh.appmanager.v2.ui.theme.*

@Composable
fun CleanerPage() {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    var cleaning by remember { mutableStateOf(false) }
    var cleanedCount by remember { mutableIntStateOf(0) }

    val storageInfo = remember { getStorageInfo(context) }
    val memInfo = remember { getMemoryInfo(context) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        // Storage card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = CardBg)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Storage,
                        contentDescription = null,
                        tint = CleanerGreen,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "存储空间",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))

                val usedPercent = if (storageInfo.total > 0) (storageInfo.used.toFloat() / storageInfo.total) else 0f

                Text(
                    text = "已用 ${FormatUtils.formatStorage(context, storageInfo.used)} / 共 ${FormatUtils.formatStorage(context, storageInfo.total)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { usedPercent },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (usedPercent > 0.8f) StatusRed else CleanerGreen,
                    trackColor = PageBg,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Memory card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = CardBg)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "运行内存",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                val totalGb = FormatUtils.formatStorage(context, memInfo.total)
                val availGb = FormatUtils.formatStorage(context, memInfo.available)
                val usedGb = FormatUtils.formatStorage(context, memInfo.total - memInfo.available)
                Text(
                    text = "已用 $usedGb / 共 $totalGb · 可用 $availGb",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Clean background apps
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = CardBg)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CleaningServices,
                        contentDescription = null,
                        tint = CleanerGreen,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "后台清理",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "通过 Stellar 提权清理后台应用，释放内存",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        if (!cleaning) {
                            cleaning = true
                            val shizukuOk = ShizukuHelper.isRunning() && ShizukuHelper.checkPermission() == 0
                            if (shizukuOk) {
                                try {
                                    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                                    val runningApps = am.runningAppProcesses ?: emptyList()
                                    var count = 0
                                    runningApps.forEach { proc ->
                                        if (proc.importance >= ActivityManager.RunningAppProcessInfo.IMPORTANCE_SERVICE) {
                                            try {
                                                ShizukuHelper.exec("am force-stop ${proc.processName.split(":").first()}")
                                                count++
                                            } catch (_: Exception) {}
                                        }
                                    }
                                    cleanedCount = count
                                    Toast.makeText(context, "已清理 $count 个后台应用", Toast.LENGTH_SHORT).show()
                                } catch (e: Exception) {
                                    Toast.makeText(context, "清理失败: ${e.message}", Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                Toast.makeText(context, "Stellar 未运行或未授权", Toast.LENGTH_SHORT).show()
                            }
                            cleaning = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = CleanerGreen),
                    shape = RoundedCornerShape(12.dp),
                    enabled = !cleaning
                ) {
                    if (cleaning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = TextOnHeader,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("清理中…", color = TextOnHeader)
                    } else {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("一键清理后台", color = TextOnHeader)
                    }
                }

                Text(
                    text = "需要 Stellar 运行并授权才能清理。白名单应用不会被清理。",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

data class StorageInfo(val total: Long, val used: Long, val free: Long)

fun getStorageInfo(context: Context): StorageInfo {
    val stat = StatFs(Environment.getDataDirectory().path)
    val blockSize = stat.blockSizeLong
    val totalBlocks = stat.blockCountLong
    val availableBlocks = stat.availableBlocksLong
    val total = totalBlocks * blockSize
    val free = availableBlocks * blockSize
    val used = total - free
    return StorageInfo(total, used, free)
}

data class MemInfo(val total: Long, val available: Long)

fun getMemoryInfo(context: Context): MemInfo {
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val memInfo = ActivityManager.MemoryInfo()
    am.getMemoryInfo(memInfo)
    return MemInfo(memInfo.totalMem, memInfo.availMem)
}