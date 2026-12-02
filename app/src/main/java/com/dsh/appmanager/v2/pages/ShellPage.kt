package com.dsh.appmanager.v2.pages

import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dsh.appmanager.v2.data.ShizukuHelper
import com.dsh.appmanager.v2.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ShellPage() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    // Stellar status
    var isRunning by remember { mutableStateOf(false) }
    var isAuthorised by remember { mutableStateOf(false) }
    var permissionState by remember { mutableIntStateOf(-1) }
    var uid by remember { mutableIntStateOf(-1) }
    var isStellarInstalled by remember { mutableStateOf(false) }

    // Shell
    var command by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("") }
    var isExecuting by remember { mutableStateOf(false) }

    fun refreshStatus() {
        isRunning = ShizukuHelper.isRunning()
        permissionState = ShizukuHelper.checkPermission()
        isAuthorised = isRunning && permissionState == 0
        uid = if (isRunning) ShizukuHelper.getUid() else -1
        isStellarInstalled = ShizukuHelper.isStellarInstalled(context)
    }

    LaunchedEffect(Unit) { refreshStatus() }

    val permissionText = when {
        !isRunning -> "—"
        permissionState == 0 -> "已授权"
        permissionState == 1 -> "等待授权"
        else -> "未授权"
    }

    val uidText = when {
        !isRunning -> "—"
        uid == 0 -> "root (0)"
        uid == 2000 -> "shell (2000)"
        uid > 0 -> "$uid"
        else -> "未知"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // ---- Stellar 提权状态 ----
        Text(
            "提权状态",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = ShellPurple
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = CardBg)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                StatusLine("Stellar 服务", isRunning, "运行中", "未运行")
                StatusLine(
                    "授权",
                    isAuthorised,
                    "已授权",
                    permissionText
                )
                StatusLine("运行身份", isRunning, uidText, "—", isRunning)
                StatusLine(
                    "Stellar App",
                    isStellarInstalled,
                    "已安装",
                    "未安装"
                )

                Spacer(modifier = Modifier.height(8.dp))

                TextButton(onClick = { refreshStatus() }) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("刷新状态")
                }
            }
        }

        // ---- Action buttons ----
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    if (isRunning && !isAuthorised) {
                        ShizukuHelper.requestPermission(context as android.app.Activity)
                    }
                },
                enabled = isRunning && !isAuthorised,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).height(40.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ShellPurple),
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
                if (isAuthorised) {
                    Text("已授权", fontSize = MaterialTheme.typography.labelMedium.fontSize)
                } else {
                    Text("请求授权", fontSize = MaterialTheme.typography.labelMedium.fontSize)
                }
            }

            Button(
                onClick = { ShizukuHelper.openStellar(context) },
                enabled = isStellarInstalled,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).height(40.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ShellPurple),
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
                Text("打开 Stellar", fontSize = MaterialTheme.typography.labelMedium.fontSize)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    try {
                        context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
                    } catch (_: Exception) {
                        Toast.makeText(context, "无法打开开发者选项", Toast.LENGTH_SHORT).show()
                    }
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).height(40.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ShellPurple.copy(alpha = 0.8f)),
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
                Text("打开无线调试", fontSize = MaterialTheme.typography.labelMedium.fontSize)
            }

            Button(
                onClick = {
                    try {
                        context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                    } catch (_: Exception) {
                        Toast.makeText(context, "无法打开电池优化", Toast.LENGTH_SHORT).show()
                    }
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).height(40.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ShellPurple.copy(alpha = 0.8f)),
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
                Text("打开电池优化", fontSize = MaterialTheme.typography.labelMedium.fontSize)
            }
        }

        Text(
            "先在里面打开 无线调试，再回 Stellar 里点 配对 / 启动；重启手机后要重新启动一次。",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )

        Spacer(modifier = Modifier.height(6.dp))
        Divider(color = CardBorder)

        // ---- Shell command ----
        Text(
            "Shell 命令",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = ShellPurple
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = CardBg)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                OutlinedTextField(
                    value = command,
                    onValueChange = { command = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("输入 shell 命令…") },
                    shape = RoundedCornerShape(12.dp),
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = PageBg,
                        unfocusedContainerColor = PageBg
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        if (command.isBlank()) return@Button
                        scope.launch {
                            isExecuting = true
                            val result = withContext(Dispatchers.IO) {
                                ShizukuHelper.executeShell(command)
                            }
                            output = result
                            isExecuting = false
                        }
                    },
                    enabled = isRunning && isAuthorised && !isExecuting,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = ShellPurple)
                ) {
                    if (isExecuting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = TextOnHeader,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("执行中…")
                    } else {
                        Icon(Icons.Default.Terminal, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("执行")
                    }
                }

                if (!isRunning || !isAuthorised) {
                    Text(
                        "需要 Stellar 运行并授权才能执行 shell 命令",
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusOrange,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }

        // Output
        if (output.isNotBlank()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CardBg)
            ) {
                SelectionContainer {
                    Text(
                        text = output,
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                    )
                }
            }
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PageBg)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "输入命令并执行，输出将显示在这里",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun StatusLine(
    label: String,
    isOk: Boolean,
    okText: String,
    notOkText: String,
    optional: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(if (isOk) StatusGreen else StatusRed)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(
            if (isOk) okText else notOkText,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = if (isOk) StatusGreen else StatusRed
        )
    }
}