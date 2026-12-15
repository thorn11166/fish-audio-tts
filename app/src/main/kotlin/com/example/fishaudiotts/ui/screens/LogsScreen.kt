package com.example.fishaudiotts.ui.screens

import android.content.Intent
import android.media.MediaPlayer
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.fishaudiotts.ui.components.EmptyState
import com.example.fishaudiotts.util.DebugAudioManager
import com.example.fishaudiotts.util.FileLogger
import com.example.fishaudiotts.util.RequestLogEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Logs screen for viewing request history, debug audio files, and text logs.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogsScreen(
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val logger = remember { FileLogger.getInstance(context) }
    val debugAudioManager = remember { DebugAudioManager(context) }

    var selectedTab by remember { mutableStateOf(0) }
    var textLogs by remember { mutableStateOf("Loading logs...") }
    val requestLogs = remember { mutableStateListOf<RequestLogEntry>() }
    val audioFiles = remember { mutableStateListOf<File>() }

    LaunchedEffect(Unit) {
        refreshData(logger, debugAudioManager, { textLogs = it }, requestLogs, audioFiles)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Debug logs") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            scope.launch { shareLogs(context, logger) }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share logs"
                        )
                    }
                    IconButton(
                        onClick = {
                            logger.clearLogs()
                            logger.clearRequestLogs()
                            debugAudioManager.clearDebugAudioFiles()
                            scope.launch {
                                refreshData(logger, debugAudioManager, { textLogs = it }, requestLogs, audioFiles)
                            }
                            textLogs = "Logs cleared"
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Clear logs"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Requests (${requestLogs.size})") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Audio (${audioFiles.size})") }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Text") }
                )
            }

            when (selectedTab) {
                0 -> RequestLogsList(logs = requestLogs)
                1 -> AudioFilesList(files = audioFiles)
                2 -> TextLogsView(textLogs = textLogs)
            }
        }
    }
}

@Composable
private fun RequestLogsList(logs: List<RequestLogEntry>) {
    if (logs.isEmpty()) {
        EmptyState(
            icon = Icons.Rounded.History,
            title = "No request logs yet",
            subtitle = "Requests you make will show up here, newest first.",
            modifier = Modifier.padding(top = 32.dp)
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(logs) { entry ->
            RequestLogItem(entry = entry)
        }
    }
}

@Composable
private fun RequestLogItem(entry: RequestLogEntry) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.timestamp,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${entry.model} · ${entry.text.take(40)}${if (entry.text.length > 40) "…" else ""}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = if (entry.success) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    },
                    contentColor = if (entry.success) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onErrorContainer
                    },
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = if (entry.success) "OK" else "FAIL",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (expanded) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DetailRow(label = "Model", value = entry.model)
                    DetailRow(label = "Text", value = entry.text)
                    DetailRow(label = "Voice ID", value = entry.referenceId ?: "default")
                    DetailRow(label = "Format", value = entry.format)
                    DetailRow(label = "Sample rate", value = entry.sampleRate?.toString() ?: "default")
                    DetailRow(label = "Response size", value = entry.responseSize?.let { "$it bytes" } ?: "N/A")
                    DetailRow(label = "Duration", value = "${entry.durationMs} ms")
                    if (!entry.error.isNullOrBlank()) {
                        DetailRow(label = "Error", value = entry.error, valueColor = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SelectionContainer {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = valueColor
            )
        }
    }
}

@Composable
private fun AudioFilesList(files: List<File>) {
    val scope = rememberCoroutineScope()
    var currentlyPlaying by remember { mutableStateOf<MediaPlayer?>(null) }

    if (files.isEmpty()) {
        EmptyState(
            icon = Icons.Rounded.Audiotrack,
            title = "No debug audio yet",
            subtitle = "Debug builds keep the last 50 generated audio files here.",
            modifier = Modifier.padding(top = 32.dp)
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(files, key = { it.absolutePath }) { file ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Audiotrack,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = file.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${file.length()} bytes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalIconButton(
                        onClick = {
                            scope.launch {
                                try {
                                    currentlyPlaying?.release()
                                    val player = withContext(Dispatchers.IO) {
                                        MediaPlayer().apply {
                                            setDataSource(file.absolutePath)
                                            setOnCompletionListener { release() }
                                            setOnErrorListener { _, _, _ ->
                                                release()
                                                true
                                            }
                                            prepare()
                                        }
                                    }
                                    player.start()
                                    currentlyPlaying = player
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Play audio file"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TextLogsView(textLogs: String) {
    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        SelectionContainer {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                Text(
                    text = textLogs,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

private suspend fun refreshData(
    logger: FileLogger,
    debugAudioManager: DebugAudioManager,
    onTextLogs: (String) -> Unit,
    requestLogs: MutableList<RequestLogEntry>,
    audioFiles: MutableList<File>
) {
    withContext(Dispatchers.IO) {
        onTextLogs(logger.getLogs() + "\n\n=== CRASH LOGS ===\n\n" + logger.getCrashLogs())
        requestLogs.clear()
        requestLogs.addAll(logger.getRequestLogs())
        audioFiles.clear()
        audioFiles.addAll(debugAudioManager.getDebugAudioFiles())
    }
}

private suspend fun shareLogs(context: android.content.Context, logger: FileLogger) {
    val logContent = logger.getLogsForSharing()

    val shareFile = File(context.cacheDir, "fish_audio_tts_logs.txt")
    shareFile.writeText(logContent)

    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        shareFile
    )

    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "Fish Audio TTS Logs")
        putExtra(Intent.EXTRA_TEXT, "Debug logs from Fish Audio TTS app")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    context.startActivity(
        Intent.createChooser(intent, "Share Logs")
    )
}
