package com.dsh.appmanager.v2.pages

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dsh.appmanager.v2.ui.theme.*
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

data class QuickSettingItem(
    val id: String,
    val name: String,
    val note: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun QuickSettingsPage() {
    val context = LocalContext.current
    var pinnedIds by remember {
        mutableStateOf(loadPinnedIds(context))
    }

    var searchQuery by remember { mutableStateOf("") }
    var expandedApp by remember { mutableStateOf<String?>(null) }
    var isPerAppMode by remember { mutableStateOf(false) }

    val allApps = remember { getInstalledApps(context) }

    val filteredApps = remember(allApps, searchQuery) {
        if (searchQuery.isBlank()) allApps
        else allApps.filter { it.appName.contains(searchQuery, ignoreCase = true) }
    }

    val systemItems = listOf(
        QuickSettingItem("battery", "电池优化", "打开所有应用的电池优化列表", Icons.Default.BatterySaver) {
            try { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
            catch (_: Exception) { Toast.makeText(context, "这台手机打不开这个设置页", Toast.LENGTH_SHORT).show() }
        },
        QuickSettingItem("autostart", "自启动管理", "打开荣耀的应用启动管理，在里面手动打开开关", Icons.Default.Autorenew) {
            openAutostart(context, null)
        },
        QuickSettingItem("accessibility", "无障碍设置", "打开无障碍设置", Icons.Default.Accessibility) {
            try { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
            catch (_: Exception) { Toast.makeText(context, "这台手机打不开这个设置页", Toast.LENGTH_SHORT).show() }
        },
        QuickSettingItem("powersaver", "省电模式", "打开省电模式设置", Icons.Default.PowerSettingsNew) {
            try { context.startActivity(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)) }
            catch (_: Exception) { Toast.makeText(context, "这台手机打不开这个设置页", Toast.LENGTH_SHORT).show() }
        },
        QuickSettingItem("notifications", "通知设置", "打开通知设置", Icons.Default.Notifications) {
            try { context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }) }
            catch (_: Exception) { Toast.makeText(context, "这台手机打不开这个设置页", Toast.LENGTH_SHORT).show() }
        },
        QuickSettingItem("apps", "应用管理", "打开应用管理列表", Icons.Default.Apps) {
            try { context.startActivity(Intent(Settings.ACTION_MANAGE_ALL_APPLICATIONS_SETTINGS)) }
            catch (_: Exception) { Toast.makeText(context, "这台手机打不开这个设置页", Toast.LENGTH_SHORT).show() }
        },
        QuickSettingItem("defaultapps", "默认应用", "设置默认应用", Icons.Default.Settings) {
            try { context.startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)) }
            catch (_: Exception) { Toast.makeText(context, "这台手机打不开这个设置页", Toast.LENGTH_SHORT).show() }
        },
        QuickSettingItem("overlay", "悬浮窗权限", "管理悬浮窗权限", Icons.Default.OpenInFull) {
            try { context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)) }
            catch (_: Exception) { Toast.makeText(context, "这台手机打不开这个设置页", Toast.LENGTH_SHORT).show() }
        },
        QuickSettingItem("developer", "开发者选项", "打开开发者选项", Icons.Default.DeveloperMode) {
            try { context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) }
            catch (_: Exception) { Toast.makeText(context, "这台手机打不开这个设置页", Toast.LENGTH_SHORT).show() }
        },
        QuickSettingItem("storage", "存储空间", "查看存储空间", Icons.Default.Storage) {
            try { context.startActivity(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)) }
            catch (_: Exception) { Toast.makeText(context, "这台手机打不开这个设置页", Toast.LENGTH_SHORT).show() }
        },
    )

    // Sort: pinned first, then unpinned
    val sortedItems = remember(pinnedIds) {
        val pinned = systemItems.filter { it.id in pinnedIds }
        val unpinned = systemItems.filter { it.id !in pinnedIds }
        pinned + unpinned
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Toggle between system shortcuts and per-app
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = !isPerAppMode,
                onClick = { isPerAppMode = false },
                label = { Text("系统快捷") }
            )
            FilterChip(
                selected = isPerAppMode,
                onClick = { isPerAppMode = true },
                label = { Text("按应用快捷") }
            )
        }

        if (isPerAppMode) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                placeholder = { Text("搜索应用…") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                shape = RoundedCornerShape(12.dp),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CardBg,
                    unfocusedContainerColor = CardBg
                )
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
            ) {
                if (filteredApps.isEmpty()) {
                    item { Box(modifier = Modifier.padding(32.dp)) { Text("没有找到应用", color = TextSecondary) } }
                } else {
                    items(filteredApps, key = { it.packageName }) { app ->
                        PerAppRow(
                            app = app,
                            isExpanded = expandedApp == app.packageName,
                            onToggle = {
                                expandedApp = if (expandedApp == app.packageName) null else app.packageName
                            }
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(sortedItems, key = { it.id }) { item ->
                    QuickSettingRow(
                        item = item,
                        isPinned = item.id in pinnedIds,
                        onLongPress = {
                            val newPinned = if (item.id in pinnedIds) {
                                pinnedIds - item.id
                            } else {
                                pinnedIds + item.id
                            }
                            pinnedIds = newPinned
                            savePinnedIds(context, newPinned)
                            Toast.makeText(
                                context,
                                if (item.id in pinnedIds) "已取消置顶" else "已置顶",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        onClick = { item.onClick() }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun QuickSettingRow(
    item: QuickSettingItem,
    isPinned: Boolean,
    onLongPress: () -> Unit,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongPress
            ),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardBg)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = QuickSettingsCyan,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row {
                    Text(item.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    if (isPinned) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("已置顶", style = MaterialTheme.typography.labelSmall, color = QuickSettingsCyan)
                    }
                }
                Text(item.note, style = MaterialTheme.typography.bodySmall)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextSecondary)
        }
    }
}

@Composable
fun PerAppRow(
    app: AppItem,
    isExpanded: Boolean,
    onToggle: () -> Unit
) {
    val context = LocalContext.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardBg)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    bitmap = app.icon,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                    tint = Color.Unspecified
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(app.appName, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Icon(
                    if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = TextSecondary
                )
            }

            if (isExpanded) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallActionChip("应用信息") {
                        try {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = android.net.Uri.parse("package:${app.packageName}")
                            }
                            context.startActivity(intent)
                        } catch (_: Exception) {}
                    }
                    SmallActionChip("通知") {
                        try {
                            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                putExtra(Settings.EXTRA_APP_PACKAGE, app.packageName)
                            }
                            context.startActivity(intent)
                        } catch (_: Exception) {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = android.net.Uri.parse("package:${app.packageName}")
                            }
                            context.startActivity(intent)
                        }
                    }
                    SmallActionChip("电池优化") {
                        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
                        if (pm.isIgnoringBatteryOptimizations(app.packageName)) {
                            Toast.makeText(context, "已忽略优化", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "正在优化", Toast.LENGTH_SHORT).show()
                        }
                        try {
                            val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                            context.startActivity(intent)
                        } catch (_: Exception) {}
                    }
                    SmallActionChip("自启动") {
                        openAutostart(context, app.packageName)
                    }
                    SmallActionChip("悬浮窗") {
                        try {
                            val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
                                data = android.net.Uri.parse("package:${app.packageName}")
                            }
                            context.startActivity(intent)
                        } catch (_: Exception) {}
                    }
                }
            }
        }
    }
}

@Composable
fun SmallActionChip(text: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = AppManagerBlue.copy(alpha = 0.1f)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            color = AppManagerBlue
        )
    }
}

fun openAutostart(context: Context, packageName: String?) {
    val candidates = listOf(
        ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
        ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.appcontrol.activity.StartupAppControlActivity"),
        ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.optimize.process.ProtectActivity"),
        ComponentName("com.hihonor.systemmanager", "com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
        ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupAppControlActivity"),
    )

    for (cn in candidates) {
        try {
            val intent = Intent().setComponent(cn)
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                return
            }
        } catch (_: Exception) {}
    }

    Toast.makeText(context, "没找到自启动页，已打开应用信息，在里面点 电池 > 应用启动管理", Toast.LENGTH_LONG).show()
    if (packageName != null) {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = android.net.Uri.parse("package:$packageName")
            }
            context.startActivity(intent)
        } catch (_: Exception) {}
    } else {
        try {
            context.startActivity(Intent(Settings.ACTION_MANAGE_ALL_APPLICATIONS_SETTINGS))
        } catch (_: Exception) {}
    }
}

fun loadPinnedIds(context: Context): Set<String> {
    val prefs = context.getSharedPreferences("quick_settings", Context.MODE_PRIVATE)
    val json = prefs.getString("pinned_ids", null) ?: return emptySet()
    return try {
        Gson().fromJson(json, object : TypeToken<Set<String>>() {}.type)
    } catch (_: Exception) {
        emptySet()
    }
}

fun savePinnedIds(context: Context, ids: Set<String>) {
    val prefs = context.getSharedPreferences("quick_settings", Context.MODE_PRIVATE)
    prefs.edit().putString("pinned_ids", Gson().toJson(ids)).apply()
}

