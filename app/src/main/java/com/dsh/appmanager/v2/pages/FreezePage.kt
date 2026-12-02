package com.dsh.appmanager.v2.pages

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dsh.appmanager.v2.data.ShizukuHelper
import com.dsh.appmanager.v2.ui.theme.*
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// FIXED height for 已选 section (title + 3 app rows)
private const val SELECTED_SECTION_HEIGHT_DP = 196

data class FreezeAppInfo(
    val packageName: String,
    val appName: String,
    val isFrozen: Boolean,
    val icon: androidx.compose.ui.graphics.ImageBitmap?
)

@Composable
fun FreezePage() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = context.getSharedPreferences("freeze_page", Context.MODE_PRIVATE)

    // Shizuku state
    var shizukuRunning by remember { mutableStateOf(false) }
    var shizukuAuthorised by remember { mutableStateOf(false) }

    // Selected apps — persistent
    var selectedPackages by remember {
        mutableStateOf(loadSelectedPackages(context))
    }

    // App list
    var allApps by remember { mutableStateOf<List<FreezeAppInfo>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }
    var filterChip by remember { mutableStateOf(0) } // 0=全部, 1=已冻结, 2=未冻结

    // Protected packages
    val protectedPackages = remember { getProtectedPackages(context) }

    // Confirm dialog
    var showConfirmDialog by remember { mutableStateOf(false) }
    var confirmTargets by remember { mutableStateOf<List<String>>(emptyList()) }

    fun refreshShizukuState() {
        shizukuRunning = ShizukuHelper.isRunning()
        shizukuAuthorised = shizukuRunning && ShizukuHelper.checkPermission() == 0
    }

    fun refreshAppList() {
        allApps = loadFreezeApps(context)
    }

    LaunchedEffect(Unit) {
        refreshShizukuState()
        refreshAppList()
    }

    val filteredApps = remember(allApps, searchQuery, filterChip) {
        allApps.filter { app ->
            if (app.packageName in protectedPackages) return@filter false
            if (searchQuery.isNotBlank() && !app.appName.contains(searchQuery, ignoreCase = true)) return@filter false
            when (filterChip) {
                1 -> app.isFrozen
                2 -> !app.isFrozen
                else -> true
            }
        }
    }

    val frozenCount = allApps.count { it.isFrozen }

    // Build 已选 display list from selectedPackages mapped against allApps
    val selectedApps = remember(allApps, selectedPackages) {
        allApps.filter { it.packageName in selectedPackages }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Stellar banner
        if (!shizukuRunning || !shizukuAuthorised) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = StatusOrange.copy(alpha = 0.1f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "需要 Stellar 运行才能冻结",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = StatusOrange
                        )
                        Text(
                            "Stellar 未运行或未授权，冻结/解冻按钮已禁用",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    TextButton(onClick = { ShizukuHelper.openStellar(context) }) {
                        Text("打开 Stellar", color = StatusOrange)
                    }
                }
            }
        }

        // Header stats: 应用 / 已冻结 / 已选
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(FreezeIceDark)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            HeaderStat("应用", allApps.size.toString())
            HeaderStat("已冻结", frozenCount.toString())
            HeaderStat("已选", selectedPackages.size.toString())
        }

        // Select buttons bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(FreezeIceDark)
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SmallSelectButton("全选") {
                val toAdd = filteredApps.filter { it.packageName !in protectedPackages }.map { it.packageName }.toSet()
                selectedPackages = selectedPackages + toAdd
                saveSelectedPackages(context, selectedPackages)
            }
            SmallSelectButton("反选") {
                val visiblePkgs = filteredApps.filter { it.packageName !in protectedPackages }.map { it.packageName }.toSet()
                val newSelected = selectedPackages.toMutableSet()
                visiblePkgs.forEach { pkg ->
                    if (pkg in newSelected) newSelected.remove(pkg)
                    else newSelected.add(pkg)
                }
                selectedPackages = newSelected
                saveSelectedPackages(context, selectedPackages)
            }
            SmallSelectButton("清空") {
                selectedPackages = emptySet()
                saveSelectedPackages(context, selectedPackages)
            }
        }

        // 已选 section — FIXED height, always rendered
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(SELECTED_SECTION_HEIGHT_DP.dp)
                .background(CardBg)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "已选 ${selectedPackages.size} 个",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Round snowflake freeze button
                        IconButton(
                            onClick = {
                                if (selectedPackages.isNotEmpty()) {
                                    confirmTargets = selectedPackages.toList()
                                    showConfirmDialog = true
                                }
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selectedPackages.isEmpty() || !shizukuAuthorised) TextSecondary.copy(alpha = 0.3f)
                                    else FreezeIceDark
                                ),
                            enabled = selectedPackages.isNotEmpty() && shizukuAuthorised
                        ) {
                            Icon(
                                Icons.Default.AcUnit,
                                contentDescription = "冻结已选",
                                tint = TextOnHeader,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // 已选 list — internal scroll
                if (selectedApps.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "还没有选中的应用",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        items(selectedApps, key = { it.packageName }) { app ->
                            SelectedAppRow(
                                app = app,
                                onCancel = {
                                    selectedPackages = selectedPackages - app.packageName
                                    saveSelectedPackages(context, selectedPackages)
                                }
                            )
                        }
                    }
                }
            }
        }

        Divider(color = CardBorder, thickness = 1.dp)

        // Search + filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("搜索…") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                shape = RoundedCornerShape(10.dp),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CardBg,
                    unfocusedContainerColor = CardBg
                )
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = filterChip == 0,
                onClick = { filterChip = 0 },
                label = { Text("全部") }
            )
            FilterChip(
                selected = filterChip == 1,
                onClick = { filterChip = 1 },
                label = { Text("已冻结") }
            )
            FilterChip(
                selected = filterChip == 2,
                onClick = { filterChip = 2 },
                label = { Text("未冻结") }
            )
            if (filterChip != 0) {
                Text(
                    "(${filteredApps.size})",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
            }
        }

        Divider(color = CardBorder, thickness = 1.dp)

        // Main app list — weight(1f), own scroll
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (filteredApps.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("没有应用", color = TextSecondary)
                    }
                }
            } else {
                items(filteredApps, key = { it.packageName }) { app ->
                    FreezeAppRow(
                        app = app,
                        isSelected = app.packageName in selectedPackages,
                        shizukuOk = shizukuAuthorised,
                        onToggleSelect = {
                            val newSelected = if (app.packageName in selectedPackages) {
                                selectedPackages - app.packageName
                            } else {
                                selectedPackages + app.packageName
                            }
                            selectedPackages = newSelected
                            saveSelectedPackages(context, newSelected)
                        },
                        onFreeze = {
                            confirmTargets = listOf(app.packageName)
                            showConfirmDialog = true
                        },
                        onUnfreeze = {
                            scope.launch {
                                withContext(Dispatchers.IO) {
                                    val result = ShizukuHelper.exec("pm enable ${app.packageName}")
                                    withContext(Dispatchers.Main) {
                                        refreshAppList()
                                        Toast.makeText(context, "已解冻 ${app.appName}", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        }
                    )
                }
            }
        }

        // Bottom bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shadowElevation = 4.dp,
            color = CardBg
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "已选 ${selectedPackages.size} 个",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (selectedPackages.isEmpty()) {
                                Toast.makeText(context, "请先选择应用", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (!shizukuAuthorised) {
                                Toast.makeText(context, "请先启动 Stellar", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            confirmTargets = selectedPackages.toList()
                            showConfirmDialog = true
                        },
                        enabled = shizukuAuthorised && selectedPackages.isNotEmpty(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = FreezeIceDark),
                        modifier = Modifier.height(40.dp)
                    ) {
                        Text("冻结选中")
                    }
                    OutlinedButton(
                        onClick = {
                            if (selectedPackages.isEmpty()) {
                                Toast.makeText(context, "请先选择应用", Toast.LENGTH_SHORT).show()
                                return@OutlinedButton
                            }
                            if (!shizukuAuthorised) {
                                Toast.makeText(context, "请先启动 Stellar", Toast.LENGTH_SHORT).show()
                                return@OutlinedButton
                            }
                            scope.launch {
                                withContext(Dispatchers.IO) {
                                    var done = 0
                                    val failed = mutableListOf<String>()
                                    selectedPackages.forEach { pkg ->
                                        val result = ShizukuHelper.exec("pm enable $pkg")
                                        if (result.contains("Success") || !result.contains("Error")) done++
                                        else failed.add(pkg)
                                    }
                                    withContext(Dispatchers.Main) {
                                        refreshAppList()
                                        if (failed.isEmpty()) {
                                            Toast.makeText(context, "已解冻 $done 个", Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(context, "已解冻 $done 个，${failed.size} 个失败", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            }
                        },
                        enabled = shizukuAuthorised && selectedPackages.isNotEmpty(),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(40.dp)
                    ) {
                        Text("解冻选中")
                    }
                }
            }
        }
    }

    // Confirm dialog
    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text("冻结应用") },
            text = {
                val names = allApps.filter { it.packageName in confirmTargets }.map { it.appName }
                Column {
                    Text("冻结后应用图标将从桌面消失、收不到通知，数据保留，随时点解冻恢复。")
                    if (confirmTargets.size > 1) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("将冻结以下 ${confirmTargets.size} 个应用：${names.joinToString("、")}")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showConfirmDialog = false
                    scope.launch {
                        withContext(Dispatchers.IO) {
                            var done = 0
                            val failed = mutableListOf<String>()
                            confirmTargets.forEach { pkg ->
                                try {
                                    ShizukuHelper.exec("am force-stop $pkg")
                                    val result = ShizukuHelper.exec("pm disable-user --user 0 $pkg")
                                    if (result.contains("Success") || !result.contains("Error")) done++
                                    else failed.add(pkg)
                                } catch (_: Exception) {
                                    failed.add(pkg)
                                }
                            }
                            withContext(Dispatchers.Main) {
                                refreshAppList()
                                if (failed.isEmpty()) {
                                    Toast.makeText(context, "已冻结 $done 个", Toast.LENGTH_SHORT).show()
                                } else {
                                    val failedNames = allApps.filter { it.packageName in failed }.map { it.appName }
                                    Toast.makeText(
                                        context,
                                        "已冻结 $done 个，${failedNames.joinToString("、")} 冻结失败",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        }
                    }
                }) {
                    Text("冻结", color = StatusRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text("取消")
                }
            }
        )
    }
}

@Composable
fun HeaderStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = TextOnHeader)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextOnHeader.copy(alpha = 0.7f))
    }
}

@Composable
fun SmallSelectButton(text: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = TextOnHeader.copy(alpha = 0.2f)
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            color = TextOnHeader
        )
    }
}

@Composable
fun SelectedAppRow(app: FreezeAppInfo, onCancel: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (app.icon != null) {
            Icon(
                bitmap = app.icon,
                contentDescription = null,
                modifier = Modifier.size(28.dp),
                tint = Color.Unspecified
            )
            Spacer(modifier = Modifier.width(8.dp))
        } else {
            Icon(
                Icons.Default.Android,
                contentDescription = null,
                modifier = Modifier.size(28.dp),
                tint = TextSecondary
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                app.appName,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                if (app.isFrozen) "已冻结" else "正常使用",
                style = MaterialTheme.typography.labelSmall,
                color = if (app.isFrozen) StatusRed else StatusGreen
            )
        }
        IconButton(
            onClick = onCancel,
            modifier = Modifier.size(28.dp)
        ) {
            Icon(Icons.Default.Close, contentDescription = "取消选择", tint = TextSecondary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun FreezeAppRow(
    app: FreezeAppInfo,
    isSelected: Boolean,
    shizukuOk: Boolean,
    onToggleSelect: () -> Unit,
    onFreeze: () -> Unit,
    onUnfreeze: () -> Unit
) {
    val context = LocalContext.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleSelect),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = if (isSelected) FreezeIceDark.copy(alpha = 0.1f) else CardBg)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onToggleSelect() },
                colors = CheckboxDefaults.colors(checkedColor = FreezeIceDark)
            )
            if (app.icon != null) {
                Icon(
                    bitmap = app.icon,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                    tint = Color.Unspecified
                )
            } else {
                Icon(
                    Icons.Default.Android,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                    tint = TextSecondary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    app.appName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (app.isFrozen) TextSecondary else TextPrimary
                )
                if (app.isFrozen) {
                    Text("已冻结", style = MaterialTheme.typography.labelSmall, color = StatusRed)
                }
            }
            if (app.isFrozen) {
                TextButton(
                    onClick = {
                        if (!shizukuOk) {
                            Toast.makeText(context, "请先启动 Stellar", Toast.LENGTH_SHORT).show()
                            return@TextButton
                        }
                        onUnfreeze()
                    },
                    enabled = shizukuOk,
                    modifier = Modifier.height(32.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Text("解冻", color = StatusGreen, fontSize = 12.sp)
                }
            } else {
                TextButton(
                    onClick = {
                        if (!shizukuOk) {
                            Toast.makeText(context, "请先启动 Stellar", Toast.LENGTH_SHORT).show()
                            return@TextButton
                        }
                        onFreeze()
                    },
                    enabled = shizukuOk,
                    modifier = Modifier.height(32.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Text("冻结", color = FreezeIceDark, fontSize = 12.sp)
                }
            }
        }
    }
}

// Data helpers
fun loadFreezeApps(context: Context): List<FreezeAppInfo> {
    val pm = context.packageManager
    val protected = getProtectedPackages(context)
    return try {
        pm.getInstalledApplications(PackageManager.GET_META_DATA or PackageManager.MATCH_DISABLED_COMPONENTS)
            .filter { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 }
            .filter { it.packageName !in protected }
            .map { app ->
                val enabled = pm.getApplicationEnabledSetting(app.packageName)
                val isFrozen = enabled == PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER
                val icon = try {
                    val drawable = pm.getApplicationIcon(app)
                    val bitmap = android.graphics.Bitmap.createBitmap(
                        drawable.intrinsicWidth.coerceAtLeast(1),
                        drawable.intrinsicHeight.coerceAtLeast(1),
                        android.graphics.Bitmap.Config.ARGB_8888
                    )
                    val canvas = android.graphics.Canvas(bitmap)
                    drawable.setBounds(0, 0, canvas.width, canvas.height)
                    drawable.draw(canvas)
                    bitmap.asImageBitmap()
                } catch (_: Exception) {
                    null
                }
                FreezeAppInfo(
                    packageName = app.packageName,
                    appName = pm.getApplicationLabel(app).toString(),
                    isFrozen = isFrozen,
                    icon = icon
                )
            }
    } catch (_: Exception) {
        emptyList()
    }
}

fun getProtectedPackages(context: Context): Set<String> {
    val protected = mutableSetOf<String>()
    // Our own app
    protected.add(context.packageName)

    // Stellar — scan by label
    val stellarPkg = ShizukuHelper.findStellarPackage(context)
    if (stellarPkg != null) protected.add(stellarPkg)

    // Official Shizuku fallback
    protected.add("moe.shizuku.privileged.api")

    // Current launcher
    try {
        val intent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_HOME) }
        val resolveInfo = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        if (resolveInfo?.activityInfo?.packageName != null) {
            protected.add(resolveInfo.activityInfo.packageName)
        }
    } catch (_: Exception) {}

    return protected
}

fun loadSelectedPackages(context: Context): Set<String> {
    val prefs = context.getSharedPreferences("freeze_page", Context.MODE_PRIVATE)
    val json = prefs.getString("selected_packages", null) ?: return emptySet()
    return try {
        Gson().fromJson(json, object : TypeToken<Set<String>>() {}.type)
    } catch (_: Exception) {
        emptySet()
    }
}

fun saveSelectedPackages(context: Context, packages: Set<String>) {
    val prefs = context.getSharedPreferences("freeze_page", Context.MODE_PRIVATE)
    prefs.edit().putString("selected_packages", Gson().toJson(packages)).apply()
}