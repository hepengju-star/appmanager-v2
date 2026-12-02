package com.dsh.appmanager.v2.pages

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dsh.appmanager.v2.data.FormatUtils
import com.dsh.appmanager.v2.ui.theme.*
import kotlinx.coroutines.*
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun ClockPage() {
    var hours by remember { mutableIntStateOf(0) }
    var minutes by remember { mutableIntStateOf(0) }
    var seconds by remember { mutableIntStateOf(0) }

    var remainingMs by remember { mutableLongStateOf(0L) }
    var isRunning by remember { mutableStateOf(false) }
    var isPaused by remember { mutableStateOf(false) }
    var isFinished by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val running = remember { AtomicBoolean(false) }

    fun startTimer() {
        val totalMs = (hours * 3600L + minutes * 60L + seconds) * 1000L
        if (totalMs <= 0) {
            Toast.makeText(context, "请设置时间", Toast.LENGTH_SHORT).show()
            return
        }
        isRunning = true
        isPaused = false
        isFinished = false
        remainingMs = totalMs

        running.set(true)
        CoroutineScope(Dispatchers.Default).launch {
            while (running.get() && remainingMs > 0) {
                delay(100)
                remainingMs -= 100
            }
            if (remainingMs <= 0) {
                remainingMs = 0
                withContext(Dispatchers.Main) {
                    isRunning = false
                    isPaused = false
                    isFinished = true
                }
            }
        }
    }

    fun pauseTimer() {
        running.set(false)
        isPaused = true
        isRunning = false
    }

    fun resetTimer() {
        running.set(false)
        isRunning = false
        isPaused = false
        isFinished = false
        remainingMs = 0
        hours = 0
        minutes = 0
        seconds = 0
    }

    val displayText = if (isFinished) "00:00" else FormatUtils.formatDurationMs(remainingMs)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Timer display
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = CardBg)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = displayText,
                    fontSize = 56.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isFinished) StatusRed else TextPrimary
                )

                if (isFinished) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("时间到！", style = MaterialTheme.typography.titleMedium, color = StatusRed)
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Time picker (only when not running)
                if (!isRunning && !isPaused) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NumberPicker(value = hours, onValueChange = { hours = it }, label = "时", range = 0..23)
                        Text(":", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        NumberPicker(value = minutes, onValueChange = { minutes = it }, label = "分", range = 0..59)
                        Text(":", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        NumberPicker(value = seconds, onValueChange = { seconds = it }, label = "秒", range = 0..59)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Controls
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!isRunning && !isPaused && !isFinished) {
                Button(
                    onClick = { startTimer() },
                    colors = ButtonDefaults.buttonColors(containerColor = ClockPink),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("开始")
                }
            }

            if (isRunning) {
                OutlinedButton(
                    onClick = { pauseTimer() },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ClockPink)
                ) {
                    Icon(Icons.Default.Pause, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("暂停")
                }
            }

            if (isPaused) {
                Button(
                    onClick = { startTimer() },
                    colors = ButtonDefaults.buttonColors(containerColor = ClockPink),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("继续")
                }
            }

            if (isRunning || isPaused || isFinished) {
                OutlinedButton(
                    onClick = { resetTimer() },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("重置")
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Progress bar
        if (isRunning || isPaused || isFinished) {
            val totalMs = (hours * 3600L + minutes * 60L + seconds) * 1000L
            val progress = if (totalMs > 0) (remainingMs.toFloat() / totalMs) else 1f

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CardBg)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("进度", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { 1f - progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp),
                        color = ClockPink,
                        trackColor = PageBg,
                    )
                }
            }
        }
    }
}

@Composable
fun NumberPicker(
    value: Int,
    onValueChange: (Int) -> Unit,
    label: String,
    range: IntRange
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = { if (value < range.last) onValueChange(value + 1) }) {
            Icon(Icons.Default.KeyboardArrowUp, contentDescription = null, tint = ClockPink)
        }
        Text(
            text = String.format("%02d", value),
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(56.dp).padding(horizontal = 4.dp)
        )
        IconButton(onClick = { if (value > range.first) onValueChange(value - 1) }) {
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = ClockPink)
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}