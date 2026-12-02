package com.dsh.appmanager.v2.pages

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.dsh.appmanager.v2.data.FormatUtils
import com.dsh.appmanager.v2.ui.theme.*
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class RecordingFile(
    val name: String,
    val path: String,
    val size: Long,
    val date: Long,
    val duration: Long = 0
)

@Composable
fun RecorderPage() {
    val context = LocalContext.current

    var isRecording by remember { mutableStateOf(false) }
    var recordSeconds by remember { mutableIntStateOf(0) }
    var recordings by remember { mutableStateOf<List<RecordingFile>>(emptyList()) }

    var playingPath by remember { mutableStateOf<String?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var playerPosition by remember { mutableLongStateOf(0L) }
    var playerDuration by remember { mutableLongStateOf(0L) }

    var showDeleteDialog by remember { mutableStateOf<RecordingFile?>(null) }

    val mediaRecorder = remember { mutableStateOf<MediaRecorder?>(null) }
    val mediaPlayer = remember { mutableStateOf<MediaPlayer?>(null) }

    val recorderOutputFile = remember { mutableStateOf<File?>(null) }

    fun loadRecordings() {
        recordings = getRecordingsFromSystem(context)
    }

    fun startRecording() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(context, "需要录音权限才能录音", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val recorder = MediaRecorder(context).apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128000)
                setAudioSamplingRate(44100)
                setAudioChannels(2)

                val fileName = FormatUtils.formatRecordingName()
                val file = File(context.getExternalFilesDir(null), fileName)
                setOutputFile(file.absolutePath)
                recorderOutputFile.value = file
                prepare()
                start()
            }
            mediaRecorder.value = recorder
            isRecording = true
            recordSeconds = 0
        } catch (e: Exception) {
            Toast.makeText(context, "录音启动失败: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    fun stopRecording() {
        try {
            mediaRecorder.value?.apply {
                stop()
                release()
            }
            mediaRecorder.value = null

            // Move to system Recordings folder
            recorderOutputFile.value?.let { file ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Audio.Media.DISPLAY_NAME, file.name)
                        put(MediaStore.Audio.Media.MIME_TYPE, "audio/mp4")
                        put(MediaStore.Audio.Media.RELATIVE_PATH, "Recordings")
                    }
                    val uri = context.contentResolver.insert(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        values
                    )
                    if (uri != null) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            file.inputStream().use { input -> input.copyTo(out) }
                        }
                        file.delete()
                    } else {}
                } else {
                    val destDir = File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC),
                        "Recordings"
                    )
                    destDir.mkdirs()
                    val destFile = File(destDir, file.name)
                    file.renameTo(destFile)
                }
            }
            isRecording = false
            loadRecordings()
        } catch (e: Exception) {
            Toast.makeText(context, "保存失败: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    fun startPlayback(path: String) {
        // Stop any existing playback
        mediaPlayer.value?.apply {
            if (isPlaying) stop()
            release()
        }
        mediaPlayer.value = null
        isPlaying = false

        try {
            val mp = MediaPlayer().apply {
                setDataSource(path)
                prepare()
                isLooping = false
                setOnCompletionListener {
                    isPlaying = false
                    playingPath = null
                    playerPosition = 0
                    playerDuration = 0
                    release()
                    mediaPlayer.value = null
                }
            }
            mediaPlayer.value = mp
            playerDuration = mp.duration.toLong()
            playerPosition = 0
            playingPath = path
            mp.start()
            isPlaying = true
        } catch (e: Exception) {
            Toast.makeText(context, "播放失败", Toast.LENGTH_SHORT).show()
        }
    }

    fun togglePlayPause() {
        mediaPlayer.value?.let { mp ->
            if (mp.isPlaying) {
                mp.pause()
                isPlaying = false
            } else {
                mp.start()
                isPlaying = true
            }
        }
    }

    fun seekTo(position: Long) {
        mediaPlayer.value?.seekTo(position.toInt())
        playerPosition = position
    }

    fun stopPlayback() {
        mediaPlayer.value?.apply {
            if (isPlaying) stop()
            release()
        }
        mediaPlayer.value = null
        isPlaying = false
        playingPath = null
        playerPosition = 0
        playerDuration = 0
    }

    fun deleteRecording(file: RecordingFile) {
        try {
            val f = File(file.path)
            if (f.exists()) f.delete()
            // Also try content resolver for media store entries
            try {
                context.contentResolver.delete(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    "${MediaStore.Audio.Media.DATA} = ?",
                    arrayOf(file.path)
                )
            } catch (_: Exception) {}
            loadRecordings()
            Toast.makeText(context, "已删除", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(context, "删除失败", Toast.LENGTH_SHORT).show()
        }
    }

    // Timer for recording
    LaunchedEffect(isRecording) {
        if (isRecording) {
            while (isRecording) {
                delay(1000)
                recordSeconds++
            }
        }
    }

    // Poll player position
    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            while (isPlaying) {
                delay(200)
                mediaPlayer.value?.let {
                    if (it.isPlaying) playerPosition = it.currentPosition.toLong()
                }
            }
        }
    }

    DisposableEffect(Unit) {
        loadRecordings()
        onDispose {
            mediaRecorder.value?.apply { try { stop(); release() } catch (_: Exception) {} }
            mediaPlayer.value?.apply { try { if (isPlaying) stop(); release() } catch (_: Exception) {} }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Record button area
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isRecording) {
                Text(
                    FormatUtils.formatDuration(recordSeconds),
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = RecorderOrange
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text("正在录音…", style = MaterialTheme.typography.bodySmall, color = StatusRed)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Big round button
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(if (isRecording) StatusRed else RecorderOrange)
                    .clickable {
                        if (isRecording) stopRecording() else startRecording()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                    contentDescription = if (isRecording) "停止" else "录音",
                    tint = TextOnHeader,
                    modifier = Modifier.size(40.dp)
                )
            }
        }

        Divider(color = CardBorder, thickness = 1.dp)

        // Recordings list
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (recordings.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("还没有录音", color = TextSecondary)
                    }
                }
            } else {
                items(recordings, key = { it.path }) { recording ->
                    RecordingRow(
                        recording = recording,
                        isPlaying = playingPath == recording.path && isPlaying,
                        isExpanded = playingPath == recording.path,
                        playerPosition = playerPosition,
                        playerDuration = playerDuration,
                        onClick = {
                            if (playingPath == recording.path) {
                                if (isPlaying || playerPosition > 0) {
                                    // Collapse the player
                                    stopPlayback()
                                } else {
                                    startPlayback(recording.path)
                                }
                            } else {
                                stopPlayback()
                                startPlayback(recording.path)
                            }
                        },
                        onTogglePlay = { togglePlayPause() },
                        onSeek = { pos -> seekTo(pos) },
                        onDelete = { showDeleteDialog = recording }
                    )
                }
            }
        }
    }

    // Delete dialog
    showDeleteDialog?.let { recording ->
        AlertDialog(
            onDismissRequest = { showDeleteDialog = null },
            title = { Text("删除录音") },
            text = { Text("删除后无法恢复") },
            confirmButton = {
                TextButton(onClick = {
                    deleteRecording(recording)
                    showDeleteDialog = null
                }) {
                    Text("删除", color = StatusRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = null }) {
                    Text("取消")
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RecordingRow(
    recording: RecordingFile,
    isPlaying: Boolean,
    isExpanded: Boolean,
    playerPosition: Long,
    playerDuration: Long,
    onClick: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onDelete
            ),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardBg)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isPlaying) {
                    Icon(
                        Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = RecorderOrange,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Icon(
                        Icons.Default.Audiotrack,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(recording.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            FormatUtils.formatFileSize(recording.size),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            FormatUtils.formatDate(recording.date),
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (recording.duration > 0) {
                            Text(
                                FormatUtils.formatDurationMs(recording.duration),
                                style = MaterialTheme.typography.bodySmall,
                                color = RecorderOrange
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "删除",
                        tint = StatusRed,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Inline player (visible when expanded)
            if (isExpanded) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(onClick = onTogglePlay) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "暂停" else "播放",
                            tint = RecorderOrange
                        )
                    }

                    Slider(
                        value = if (playerDuration > 0) playerPosition.toFloat() / playerDuration else 0f,
                        onValueChange = { fraction ->
                            onSeek((fraction * playerDuration).toLong())
                        },
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = RecorderOrange,
                            activeTrackColor = RecorderOrange,
                            inactiveTrackColor = PageBg
                        )
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            FormatUtils.formatDurationMs(playerPosition),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Text(
                            FormatUtils.formatDurationMs(playerDuration),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

fun getRecordingsFromSystem(context: Context): List<RecordingFile> {
    val result = mutableListOf<RecordingFile>()

    // Query MediaStore for Recordings folder
    val projection = arrayOf(
        MediaStore.Audio.Media.DISPLAY_NAME,
        MediaStore.Audio.Media.DATA,
        MediaStore.Audio.Media.SIZE,
        MediaStore.Audio.Media.DATE_MODIFIED,
        MediaStore.Audio.Media.DURATION,
        MediaStore.Audio.Media.RELATIVE_PATH
    )
    val sortOrder = "${MediaStore.Audio.Media.DATE_MODIFIED} DESC"
    val selection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        "${MediaStore.Audio.Media.RELATIVE_PATH} LIKE ?"
    } else {
        "${MediaStore.Audio.Media.DATA} LIKE ?"
    }
    val selArgs = arrayOf("%Recordings%")

    try {
        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            selArgs,
            sortOrder
        )?.use { cursor ->
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
            val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_MODIFIED)
            val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)

            while (cursor.moveToNext()) {
                result.add(
                    RecordingFile(
                        name = cursor.getString(nameCol),
                        path = cursor.getString(dataCol),
                        size = cursor.getLong(sizeCol),
                        date = cursor.getLong(dateCol) * 1000,
                        duration = cursor.getLong(durCol)
                    )
                )
            }
        }
    } catch (_: Exception) {}

    // Fallback: check external storage directory
    val recordingsDir = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        null // MediaStore handles it
    } else {
        File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC),
            "Recordings"
        )
    }

    if (recordingsDir != null && recordingsDir.exists()) {
        recordingsDir.listFiles()?.forEach { file ->
            if (file.isFile && result.none { it.path == file.absolutePath }) {
                result.add(
                    RecordingFile(
                        name = file.name,
                        path = file.absolutePath,
                        size = file.length(),
                        date = file.lastModified(),
                        duration = 0
                    )
                )
            }
        }
    }

    return result.sortedByDescending { it.date }
}