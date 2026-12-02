package com.dsh.appmanager.v2.pages

import android.content.Context
import android.os.Environment
import android.widget.Toast
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dsh.appmanager.v2.data.FormatUtils
import com.dsh.appmanager.v2.ui.theme.*
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

data class FileItem(
    val file: File,
    val name: String,
    val isDirectory: Boolean,
    val size: Long,
    val lastModified: Long
)

@Composable
fun FileManagerPage() {
    val context = LocalContext.current
    var currentPath by remember { mutableStateOf(Environment.getExternalStorageDirectory().absolutePath) }
    var files by remember { mutableStateOf<List<FileItem>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }
    var sortBy by remember { mutableStateOf("name") } // name, size, date
    var sortAsc by remember { mutableStateOf(true) }
    var selectedFile by remember { mutableStateOf<FileItem?>(null) }

    fun loadFiles(path: String) {
        try {
            val dir = File(path)
            files = dir.listFiles()?.map { f ->
                FileItem(
                    file = f,
                    name = f.name,
                    isDirectory = f.isDirectory,
                    size = f.length(),
                    lastModified = f.lastModified()
                )
            }?.sortedWith(
                when (sortBy) {
                    "name" -> if (sortAsc) compareBy { it.name.lowercase() } else compareByDescending { it.name.lowercase() }
                    "size" -> if (sortAsc) compareBy { it.size } else compareByDescending { it.size }
                    "date" -> if (sortAsc) compareBy { it.lastModified } else compareByDescending { it.lastModified }
                    else -> compareBy { it.name.lowercase() }
                }
            )?.let { list ->
                list.sortedWith(compareByDescending<FileItem> { it.isDirectory }.then(compareBy { it.name }))
            } ?: emptyList()
        } catch (e: Exception) {
            files = emptyList()
            Toast.makeText(context, "无法读取目录: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(currentPath, sortBy, sortAsc) {
        loadFiles(currentPath)
    }

    val filteredFiles = remember(files, searchQuery) {
        if (searchQuery.isBlank()) files
        else files.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Current path
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = CardBg)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (currentPath != "/") {
                    IconButton(onClick = {
                        val parent = File(currentPath).parent
                        if (parent != null) currentPath = parent
                    }) {
                        Icon(Icons.Default.ArrowUpward, contentDescription = "上级", tint = FileManagerAmber)
                    }
                }
                Text(
                    text = currentPath,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Search + sort
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("搜索文件…") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )
            IconButton(onClick = {
                sortBy = when (sortBy) {
                    "name" -> "size"
                    "size" -> "date"
                    else -> "name"
                }
            }) {
                Icon(Icons.Default.Sort, contentDescription = "排序", tint = FileManagerAmber)
            }
            IconButton(onClick = { sortAsc = !sortAsc }) {
                Icon(
                    if (sortAsc) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                    contentDescription = "顺序",
                    tint = FileManagerAmber
                )
            }
        }

        // File list
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (filteredFiles.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("此目录为空", color = TextSecondary)
                    }
                }
            } else {
                items(filteredFiles, key = { it.file.absolutePath }) { item ->
                    FileRow(
                        item = item,
                        onClick = {
                            if (item.isDirectory) {
                                currentPath = item.file.absolutePath
                            } else {
                                selectedFile = item
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun FileRow(item: FileItem, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CardBg)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (item.isDirectory) Icons.Default.Folder else Icons.Default.InsertDriveFile,
                contentDescription = null,
                tint = if (item.isDirectory) FileManagerAmber else TextSecondary,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!item.isDirectory) {
                        Text(FormatUtils.formatFileSize(item.size), style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        FormatUtils.formatDate(item.lastModified),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            if (!item.isDirectory) {
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextSecondary)
            }
        }
    }
}