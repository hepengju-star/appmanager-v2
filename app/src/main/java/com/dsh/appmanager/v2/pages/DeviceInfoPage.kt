package com.dsh.appmanager.v2.pages

import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.SystemClock
import android.app.ActivityManager
import android.os.Environment
import android.os.StatFs
import android.util.DisplayMetrics
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dsh.appmanager.v2.data.FormatUtils
import com.dsh.appmanager.v2.ui.theme.*

data class BatteryInfo(
    val level: Int = 0,
    val status: String = "未知",
    val plugged: String = "—",
    val health: String = "未知",
    val temperature: Float = 0f,
    val voltage: Int = 0,
    val technology: String = "—"
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DeviceInfoPage() {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    // Static info (won't change at runtime)
    val manufacturer = remember { Build.MANUFACTURER.replaceFirstChar { it.uppercase() } }
    val model = remember { Build.MODEL }
    val device = remember { Build.DEVICE }
    val androidVersion = remember { Build.VERSION.RELEASE }
    val apiLevel = remember { Build.VERSION.SDK_INT }
    val securityPatch = remember { Build.VERSION.SECURITY_PATCH ?: "未知" }
    val hardware = remember { Build.HARDWARE }
    val cores = remember { Runtime.getRuntime().availableProcessors() }
    val arch = remember { Build.SUPPORTED_ABIS.firstOrNull() ?: "未知" }

    // Display info
    val displayMetrics = remember {
        val dm = context.resources.displayMetrics
        dm
    }
    val densityDpi = remember { displayMetrics.densityDpi }
    val density = remember { displayMetrics.density }

    // Live values
    var uptimeMs by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }

    val storageInfo = remember {
        val stat = StatFs(Environment.getDataDirectory().path)
        val blockSize = stat.blockSizeLong
        val total = stat.blockCountLong * blockSize
        val free = stat.availableBlocksLong * blockSize
        val used = total - free
        Triple(total, used, free)
    }

    val memoryInfo = remember {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        Pair(mi.totalMem, mi.totalMem - mi.availMem)
    }

    // Battery state
    var battery by remember { mutableStateOf(BatteryInfo()) }

    val batteryReceiver = remember {
        object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent == null) return
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                val pct = if (scale > 0) (level * 100 / scale) else level
                val st = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                val status = when (st) {
                    BatteryManager.BATTERY_STATUS_CHARGING -> "充电中"
                    BatteryManager.BATTERY_STATUS_DISCHARGING -> "未充电"
                    BatteryManager.BATTERY_STATUS_FULL -> "已充满"
                    BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "未充电"
                    else -> "未知"
                }
                val pl = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1)
                val plugged = when (pl) {
                    BatteryManager.BATTERY_PLUGGED_AC -> "交流电"
                    BatteryManager.BATTERY_PLUGGED_USB -> "USB"
                    BatteryManager.BATTERY_PLUGGED_WIRELESS -> "无线"
                    else -> "—"
                }
                val health = intent.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
                val healthStr = when (health) {
                    BatteryManager.BATTERY_HEALTH_GOOD -> "良好"
                    BatteryManager.BATTERY_HEALTH_OVERHEAT -> "过热"
                    BatteryManager.BATTERY_HEALTH_DEAD -> "损坏"
                    BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "电压过高"
                    BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "未知"
                    BatteryManager.BATTERY_HEALTH_COLD -> "过冷"
                    else -> "未知"
                }
                val temp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
                val volt = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
                val tech = intent.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY) ?: "—"

                battery = BatteryInfo(pct, status, plugged, healthStr, temp / 10f, volt, tech)
            }
        }
    }

    fun refresh() {
        uptimeMs = SystemClock.elapsedRealtime()
    }

    DisposableEffect(Unit) {
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        context.registerReceiver(batteryReceiver, filter)
        onDispose { context.unregisterReceiver(batteryReceiver) }
    }

    val totalStorageStr = FormatUtils.formatStorage(context, storageInfo.first)
    val usedStorageStr = FormatUtils.formatStorage(context, storageInfo.second)
    val freeStorageStr = FormatUtils.formatStorage(context, storageInfo.third)
    val totalMemStr = FormatUtils.formatStorage(context, memoryInfo.first)
    val usedMemStr = FormatUtils.formatStorage(context, memoryInfo.second)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Refresh button
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            IconButton(onClick = { refresh() }) {
                Icon(Icons.Default.Refresh, contentDescription = "刷新", tint = DeviceInfoSlate)
            }
        }

        // 手机 section
        InfoSection("手机") {
            InfoRow("品牌 / 型号", "$manufacturer $model") { value ->
                copyToClipboard(context, value)
            }
            InfoRow("设备代号", device) { value -> copyToClipboard(context, value) }
            InfoRow("系统版本", "Android $androidVersion / API $apiLevel") { value ->
                copyToClipboard(context, value)
            }
            InfoRow("安全补丁", securityPatch) { value -> copyToClipboard(context, value) }
            InfoRow("运行时长", FormatUtils.formatUptime(uptimeMs)) { value ->
                copyToClipboard(context, value)
            }
        }

        // 屏幕 section
        InfoSection("屏幕") {
            InfoRow(
                "分辨率",
                "${displayMetrics.widthPixels} × ${displayMetrics.heightPixels}"
            ) { value -> copyToClipboard(context, value) }
            InfoRow(
                "屏幕密度",
                "$densityDpi dpi / ${density}x"
            ) { value -> copyToClipboard(context, value) }
            InfoRow(
                "刷新率",
                if (Build.VERSION.SDK_INT >= 23) {
                    try {
                        val display = (context as android.app.Activity?)?.windowManager?.defaultDisplay
                        val refreshRate = display?.refreshRate ?: 60f
                        "${refreshRate.toInt()} Hz"
                    } catch (_: Exception) {
                        "—"
                    }
                } else "—"
            ) { value -> copyToClipboard(context, value) }
        }

        // 处理器 section
        InfoSection("处理器") {
            InfoRow("芯片", hardware) { value -> copyToClipboard(context, value) }
            InfoRow("核心数", "$cores 核") { value -> copyToClipboard(context, value) }
            InfoRow("架构", arch) { value -> copyToClipboard(context, value) }
        }

        // 存储 section
        InfoSection("存储") {
            val usedPercent = if (storageInfo.first > 0) storageInfo.second.toFloat() / storageInfo.first else 0f
            Column {
                InfoRow("内部存储", "已用 $usedStorageStr / 共 $totalStorageStr") { value ->
                    copyToClipboard(context, value)
                }
                LinearProgressIndicator(
                    progress = { usedPercent },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp),
                    color = if (usedPercent > 0.8f) StatusRed else CleanerGreen,
                    trackColor = PageBg,
                )
            }
            InfoRow("可用存储", freeStorageStr) { value -> copyToClipboard(context, value) }
        }

        // 内存 section
        InfoSection("内存") {
            InfoRow("运行内存", "已用 $usedMemStr / 共 $totalMemStr") { value ->
                copyToClipboard(context, value)
            }
        }

        // 电池 section
        InfoSection("电池") {
            InfoRow("电量", "${battery.level}%") { value -> copyToClipboard(context, value) }
            InfoRow("状态", battery.status) { value -> copyToClipboard(context, value) }
            InfoRow("充电方式", battery.plugged) { value -> copyToClipboard(context, value) }
            InfoRow("健康", battery.health) { value -> copyToClipboard(context, value) }
            InfoRow("温度", "${battery.temperature}°C") { value -> copyToClipboard(context, value) }
            InfoRow("电压", "${battery.voltage} mV") { value -> copyToClipboard(context, value) }
            InfoRow("技术", battery.technology) { value -> copyToClipboard(context, value) }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Copy all button
        Button(
            onClick = {
                val text = buildString {
                    appendLine("设备信息（应用管家）")
                    appendLine("品牌型号：$manufacturer $model")
                    appendLine("系统：Android $androidVersion / API $apiLevel")
                    appendLine("安全补丁：$securityPatch")
                    appendLine("屏幕：${displayMetrics.widthPixels} × ${displayMetrics.heightPixels}，$densityDpi dpi，${try {
                        val display = (context as? android.app.Activity?)?.windowManager?.defaultDisplay
                        (display?.refreshRate?.toInt() ?: 60)
                    } catch (_: Exception) { 60 }} Hz")
                    appendLine("芯片：$hardware，$cores 核，$arch")
                    appendLine("存储：已用 $usedStorageStr / 共 $totalStorageStr，可用 $freeStorageStr")
                    appendLine("内存：已用 $usedMemStr / 共 $totalMemStr")
                    appendLine("电池：${battery.level}%，${battery.status}，${battery.health}，${battery.temperature}°C，${battery.voltage} mV")
                }
                copyToClipboard(context, text)
                Toast.makeText(context, "已复制全部设备信息", Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = DeviceInfoSlate)
        ) {
            Text("复制全部信息")
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun InfoSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardBg)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = DeviceInfoSlate,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Column(content = content)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun InfoRow(label: String, value: String, onLongPress: (String) -> Unit) {
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = {},
                onLongClick = {
                    onLongPress(label)
                    Toast.makeText(
                        context,
                        "已复制 $label",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            )
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            modifier = Modifier.weight(0.4f)
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = TextPrimary,
            modifier = Modifier.weight(0.6f)
        )
    }
}

fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText("device_info", text)
    clipboard.setPrimaryClip(clip)
}